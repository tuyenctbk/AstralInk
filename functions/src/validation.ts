export const ALLOWED_MODELS = new Set([
  "gemini-3.8-flash",
  "gemini-3.5-flash-lite",
  "gemini-4-hydrogen"
]);

export const ALLOWED_FEATURES = new Set([
  "SYNTHESIS",
  "VISION",
  "ORACLE",
  "CHAT",
  "DREAM"
]);

export const ALLOWED_IMAGE_MIME_TYPES = new Set([
  "image/jpeg",
  "image/png"
]);

export const MAX_PROMPT_LENGTH = 12_000;
export const MAX_SYSTEM_INSTRUCTION_LENGTH = 3_000;
export const MAX_INLINE_IMAGE_BASE64_LENGTH = 5_500_000; // ~4 MB decoded

export interface GeminiProxyRequest {
  feature: "SYNTHESIS" | "VISION" | "ORACLE" | "CHAT" | "DREAM";
  model: string;
  prompt: string;
  systemInstruction?: string;
  responseMimeType?: "text/plain" | "application/json";
  maxOutputTokens?: number;
  inlineImageBase64?: string;
  inlineImageMimeType?: string;
  dateIso?: string;
}

export interface ValidationResult {
  ok: true;
  value: GeminiProxyRequest;
}

export interface ValidationError {
  ok: false;
  message: string;
}

const ISO_DATE_REGEX = /^\d{4}-\d{2}-\d{2}$/;
const BASE64_REGEX = /^[A-Za-z0-9+/=\s]+$/;

export function validateProxyPayload(raw: unknown): ValidationResult | ValidationError {
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) {
    return { ok: false, message: "Request body must be a JSON object." };
  }
  const body = raw as Record<string, unknown>;

  const feature = typeof body.feature === "string" ? body.feature.trim().toUpperCase() : "";
  if (!ALLOWED_FEATURES.has(feature)) {
    return { ok: false, message: "Invalid or unsupported feature category." };
  }

  const requestedModel = typeof body.model === "string" && body.model.trim().length > 0
    ? body.model.trim()
    : "gemini-3.8-flash";
  if (!ALLOWED_MODELS.has(requestedModel)) {
    return { ok: false, message: "Requested model is not in the server allowlist." };
  }

  const prompt = typeof body.prompt === "string" ? body.prompt.trim() : "";
  if (prompt.length === 0 || prompt.length > MAX_PROMPT_LENGTH) {
    return { ok: false, message: `Prompt must be between 1 and ${MAX_PROMPT_LENGTH} characters.` };
  }

  let systemInstruction: string | undefined;
  if (body.systemInstruction !== undefined) {
    if (typeof body.systemInstruction !== "string" || body.systemInstruction.length > MAX_SYSTEM_INSTRUCTION_LENGTH) {
      return { ok: false, message: "System instruction exceeds maximum allowed length." };
    }
    systemInstruction = body.systemInstruction.trim();
  }

  let responseMimeType: "text/plain" | "application/json" | undefined;
  if (body.responseMimeType !== undefined) {
    if (body.responseMimeType !== "text/plain" && body.responseMimeType !== "application/json") {
      return { ok: false, message: "Unsupported responseMimeType." };
    }
    responseMimeType = body.responseMimeType;
  }

  let maxOutputTokens: number | undefined;
  if (body.maxOutputTokens !== undefined) {
    if (typeof body.maxOutputTokens !== "number" || !Number.isInteger(body.maxOutputTokens) || body.maxOutputTokens < 16 || body.maxOutputTokens > 8192) {
      return { ok: false, message: "maxOutputTokens must be an integer between 16 and 8192." };
    }
    maxOutputTokens = body.maxOutputTokens;
  }

  let inlineImageBase64: string | undefined;
  let inlineImageMimeType: string | undefined;
  if (body.inlineImageBase64 !== undefined) {
    if (typeof body.inlineImageBase64 !== "string" || body.inlineImageBase64.length === 0 || body.inlineImageBase64.length > MAX_INLINE_IMAGE_BASE64_LENGTH) {
      return { ok: false, message: "Inline image payload exceeds the 4 MB limit." };
    }
    if (!BASE64_REGEX.test(body.inlineImageBase64)) {
      return { ok: false, message: "Inline image payload is not valid base64." };
    }
    const mime = typeof body.inlineImageMimeType === "string" ? body.inlineImageMimeType.trim().toLowerCase() : "";
    if (!ALLOWED_IMAGE_MIME_TYPES.has(mime)) {
      return { ok: false, message: "Only image/jpeg and image/png uploads are accepted." };
    }
    inlineImageBase64 = body.inlineImageBase64.replace(/\s+/g, "");
    inlineImageMimeType = mime;
  }

  let dateIso: string | undefined;
  if (body.dateIso !== undefined) {
    if (typeof body.dateIso !== "string" || !ISO_DATE_REGEX.test(body.dateIso)) {
      return { ok: false, message: "dateIso must use YYYY-MM-DD format." };
    }
    dateIso = body.dateIso;
  }

  return {
    ok: true,
    value: {
      feature: feature as GeminiProxyRequest["feature"],
      model: requestedModel,
      prompt,
      systemInstruction,
      responseMimeType,
      maxOutputTokens,
      inlineImageBase64,
      inlineImageMimeType,
      dateIso
    }
  };
}
