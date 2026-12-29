import { initializeApp } from "firebase-admin/app";
import { getAppCheck } from "firebase-admin/app-check";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";
import { HttpsError, onCall, onRequest } from "firebase-functions/v2/https";
import { defineSecret } from "firebase-functions/params";
import { logger } from "firebase-functions";
import {
  refundQuotaAtomically,
  reserveQuotaAtomically,
  todayUtcIso
} from "./quotaTransaction.js";
import { GeminiProxyRequest, validateProxyPayload } from "./validation.js";

const app = initializeApp();

// Target the configured named Firestore database when FIRESTORE_DATABASE_ID is set
const FIRESTORE_DATABASE_ID = process.env.FIRESTORE_DATABASE_ID?.trim();

const db = FIRESTORE_DATABASE_ID
  ? getFirestore(app, FIRESTORE_DATABASE_ID)
  : getFirestore(app);

// Store GEMINI_API_KEY exclusively in Firebase Secret Manager (never exposed to Android clients)
const geminiApiKeySecret = defineSecret("GEMINI_API_KEY");

const UPSTREAM_TIMEOUT_MS = 45_000;

interface GeminiUpstreamResult {
  text: string;
  modelUsed: string;
  cascadedToLite: boolean;
}

async function invokeGeminiUpstream(
  apiKey: string,
  model: string,
  payload: GeminiProxyRequest
): Promise<string> {
  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`;

  const parts: Array<Record<string, unknown>> = [];
  if (payload.inlineImageBase64 && payload.inlineImageMimeType) {
    parts.push({
      inline_data: {
        mime_type: payload.inlineImageMimeType,
        data: payload.inlineImageBase64
      }
    });
  }
  parts.push({ text: payload.prompt });

  const requestBody: Record<string, unknown> = {
    contents: [{ role: "user", parts }]
  };

  if (payload.systemInstruction) {
    requestBody.system_instruction = {
      parts: [{ text: payload.systemInstruction }]
    };
  }

  const generationConfig: Record<string, unknown> = {};
  if (payload.responseMimeType) {
    generationConfig.responseMimeType = payload.responseMimeType;
  }
  if (payload.maxOutputTokens) {
    generationConfig.maxOutputTokens = payload.maxOutputTokens;
  }
  // Keep thinking latency bounded per Gemini 3.x/4.x guidelines
  generationConfig.thinkingConfig = {
    thinkingLevel: model === "gemini-3.5-flash-lite" ? "MINIMAL" : "LOW"
  };
  requestBody.generationConfig = generationConfig;

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), UPSTREAM_TIMEOUT_MS);

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": apiKey
      },
      body: JSON.stringify(requestBody),
      signal: controller.signal
    });

    const rawText = await response.text();
    if (!response.ok) {
      const err = new Error(`Upstream Gemini error (HTTP ${response.status})`) as Error & { status?: number };
      err.status = response.status;
      throw err;
    }

    const parsed = JSON.parse(rawText) as {
      candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
    };
    const out = (parsed.candidates?.[0]?.content?.parts ?? [])
      .map((p) => p.text ?? "")
      .join("")
      .trim();

    if (!out) {
      throw new Error("Gemini returned an empty response.");
    }
    return out;
  } finally {
    clearTimeout(timeout);
  }
}

async function runWithServerFailover(
  apiKey: string,
  primaryModel: string,
  payload: GeminiProxyRequest
): Promise<GeminiUpstreamResult> {
  try {
    const text = await invokeGeminiUpstream(apiKey, primaryModel, payload);
    return { text, modelUsed: primaryModel, cascadedToLite: false };
  } catch (err) {
    const status = (err as { status?: number })?.status;
    const isTransient = status === 429 || status === 503 || status === 504 || (err as Error)?.name === "AbortError";
    if (!isTransient || primaryModel === "gemini-3.5-flash-lite") {
      throw err;
    }
    logger.warn("Primary model hit transient error; cascading to gemini-3.5-flash-lite", { status });
    const liteText = await invokeGeminiUpstream(apiKey, "gemini-3.5-flash-lite", payload);
    return { text: liteText, modelUsed: "gemini-3.5-flash-lite", cascadedToLite: true };
  }
}

async function executeVerifiedProxyFlow(
  uid: string,
  rawPayload: unknown,
  apiKey: string
) {
  const validated = validateProxyPayload(rawPayload);
  if (!validated.ok) {
    throw new HttpsError("invalid-argument", validated.message);
  }
  const req = validated.value;
  // Always derive dateIso strictly on the server so clients cannot reset quota by alternating dates
  const dateIso = todayUtcIso();

  // Step 1: Atomic Firestore deduction BEFORE calling Gemini
  const reservation = await reserveQuotaAtomically(db, uid, req.feature, req.model, dateIso);
  if (!reservation.allowed) {
    throw new HttpsError(
      "resource-exhausted",
      "Daily free AI quota exhausted. Claim grace credits or try again after reset."
    );
  }

  // Step 2: Forward to Gemini API with automatic server-side atomic refund on ANY failure
  try {
    const aiResult = await runWithServerFailover(apiKey, reservation.effectiveModel, req);
    return {
      text: aiResult.text,
      modelUsed: aiResult.modelUsed,
      cascadedToLite: aiResult.cascadedToLite,
      remainingQuota: reservation.remaining,
      dailyLimit: reservation.dailyLimit,
      quotaSnapshot: reservation.snapshot
    };
  } catch (err) {
    logger.error("Gemini proxy call failed; refunding user quota atomically", {
      uid,
      feature: req.feature
    });
    await refundQuotaAtomically(db, uid, req.feature, dateIso).catch((refundErr) => {
      logger.error("Failed to refund quota after upstream error", { uid, refundErr });
    });

    const status = (err as { status?: number })?.status;
    if (status === 429) {
      throw new HttpsError("resource-exhausted", "Upstream AI rate limit reached. Your credit was refunded.");
    }
    throw new HttpsError("unavailable", "AI generation failed temporarily. Your credit was refunded.");
  }
}

/**
 * 1. Firebase Callable Function (Preferred):
 * Automatically enforces Firebase App Check attestation (`enforceAppCheck: true`) and Firebase Auth.
 */
export const geminiProxyCallable = onCall(
  {
    region: "us-central1",
    enforceAppCheck: true,
    consumeAppCheckToken: false,
    secrets: [geminiApiKeySecret],
    timeoutSeconds: 120,
    memory: "256MiB"
  },
  async (request) => {
    if (!request.auth?.uid) {
      throw new HttpsError("unauthenticated", "Sign in with Google is required.");
    }
    const apiKey = geminiApiKeySecret.value().trim();
    if (!apiKey) {
      throw new HttpsError("failed-precondition", "Server GEMINI_API_KEY secret is not configured.");
    }
    return executeVerifiedProxyFlow(request.auth.uid, request.data, apiKey);
  }
);

/**
 * 2. Direct HTTPS Function for native Android HttpURLConnection clients:
 * Explicitly verifies BOTH `X-Firebase-AppCheck` and `Authorization: Bearer <Firebase ID Token>`
 * via Firebase Admin SDK before forwarding requests to Gemini.
 */
export const geminiProxyHttp = onRequest(
  {
    region: "us-central1",
    secrets: [geminiApiKeySecret],
    timeoutSeconds: 120,
    memory: "256MiB",
    cors: false
  },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method Not Allowed" });
      return;
    }

    // Verify Firebase App Check token first (reject unattested callers immediately)
    const appCheckToken = req.header("X-Firebase-AppCheck")?.trim();
    if (!appCheckToken) {
      res.status(401).json({ error: "Missing Firebase App Check token." });
      return;
    }
    try {
      await getAppCheck(app).verifyToken(appCheckToken);
    } catch {
      res.status(401).json({ error: "Invalid or expired Firebase App Check token." });
      return;
    }

    // Verify Firebase Auth Bearer ID token
    const authHeader = req.header("Authorization") ?? "";
    const idToken = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
    if (!idToken) {
      res.status(401).json({ error: "Missing Firebase Auth Bearer token." });
      return;
    }
    let uid: string;
    try {
      const decoded = await getAuth(app).verifyIdToken(idToken, true);
      uid = decoded.uid;
    } catch {
      res.status(401).json({ error: "Invalid or revoked Firebase Auth token." });
      return;
    }

    const apiKey = geminiApiKeySecret.value().trim();
    if (!apiKey) {
      res.status(503).json({ error: "Server Gemini secret is not configured." });
      return;
    }

    try {
      const result = await executeVerifiedProxyFlow(uid, req.body, apiKey);
      res.status(200).json(result);
    } catch (err) {
      if (err instanceof HttpsError) {
        const httpCode =
          err.code === "invalid-argument" ? 400
            : err.code === "unauthenticated" ? 401
            : err.code === "resource-exhausted" ? 429
            : 503;
        res.status(httpCode).json({ error: err.message, code: err.code });
        return;
      }
      logger.error("Unhandled proxy error", { uid });
      res.status(500).json({ error: "Internal server error." });
    }
  }
);
