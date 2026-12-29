import { FieldValue, Firestore } from "firebase-admin/firestore";
import type { GeminiProxyRequest } from "./validation.js";

export const DAILY_BASE_QUOTA = 15;
export const MAX_COUNTER_VALUE = 500;
export const MAX_GRACE_CREDITS = 10;

export type FeatureKey = GeminiProxyRequest["feature"];

export interface DailyQuotaDoc {
  userId: string;
  dateIso: string;
  synthesisUsed: number;
  visionUsed: number;
  oracleUsed: number;
  chatUsed: number;
  dreamUsed: number;
  bonusGraceCredits: number;
  graceClaimed: boolean;
  ecoLiteMode: boolean;
  fallbackCascadeCount: number;
}

export interface QuotaReservationResult {
  allowed: boolean;
  effectiveModel: string;
  remaining: number;
  dailyLimit: number;
  snapshot: DailyQuotaDoc;
}

export function todayUtcIso(now: Date = new Date()): string {
  const y = now.getUTCFullYear();
  const m = String(now.getUTCMonth() + 1).padStart(2, "0");
  const d = String(now.getUTCDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

export function totalUsedOf(doc: DailyQuotaDoc): number {
  return doc.synthesisUsed + doc.visionUsed + doc.oracleUsed + doc.chatUsed + doc.dreamUsed;
}

export function normalizeQuotaDoc(
  userId: string,
  dateIso: string,
  raw: Record<string, unknown> | undefined
): DailyQuotaDoc {
  const ecoLite = Boolean(raw?.ecoLiteMode);
  if (!raw || raw.dateIso !== dateIso) {
    return {
      userId,
      dateIso,
      synthesisUsed: 0,
      visionUsed: 0,
      oracleUsed: 0,
      chatUsed: 0,
      dreamUsed: 0,
      bonusGraceCredits: 0,
      graceClaimed: false,
      ecoLiteMode: ecoLite,
      fallbackCascadeCount: 0
    };
  }
  const safeInt = (val: unknown, max: number) =>
    typeof val === "number" && Number.isFinite(val)
      ? Math.max(0, Math.min(max, Math.trunc(val)))
      : 0;

  return {
    userId,
    dateIso,
    synthesisUsed: safeInt(raw.synthesisUsed, MAX_COUNTER_VALUE),
    visionUsed: safeInt(raw.visionUsed, MAX_COUNTER_VALUE),
    oracleUsed: safeInt(raw.oracleUsed, MAX_COUNTER_VALUE),
    chatUsed: safeInt(raw.chatUsed, MAX_COUNTER_VALUE),
    dreamUsed: safeInt(raw.dreamUsed, MAX_COUNTER_VALUE),
    bonusGraceCredits: safeInt(raw.bonusGraceCredits, MAX_GRACE_CREDITS),
    graceClaimed: Boolean(raw.graceClaimed),
    ecoLiteMode: ecoLite,
    fallbackCascadeCount: safeInt(raw.fallbackCascadeCount, MAX_COUNTER_VALUE)
  };
}

export function applyFeatureDelta(doc: DailyQuotaDoc, feature: FeatureKey, delta: 1 | -1): DailyQuotaDoc {
  const clamp = (n: number) => Math.max(0, Math.min(MAX_COUNTER_VALUE, n));
  switch (feature) {
    case "SYNTHESIS":
      return { ...doc, synthesisUsed: clamp(doc.synthesisUsed + delta) };
    case "VISION":
      return { ...doc, visionUsed: clamp(doc.visionUsed + delta) };
    case "ORACLE":
      return { ...doc, oracleUsed: clamp(doc.oracleUsed + delta) };
    case "CHAT":
      return { ...doc, chatUsed: clamp(doc.chatUsed + delta) };
    case "DREAM":
      return { ...doc, dreamUsed: clamp(doc.dreamUsed + delta) };
  }
}

/**
 * Atomically checks and reserves 1 daily credit in Firestore inside a transaction.
 * Auto-downgrades model to gemini-3.5-flash-lite when >=80% quota is consumed or ecoLiteMode is active.
 */
export async function reserveQuotaAtomically(
  db: Firestore,
  userId: string,
  feature: FeatureKey,
  requestedModel: string,
  dateIso: string = todayUtcIso()
): Promise<QuotaReservationResult> {
  const docRef = db.collection("users").document(userId).collection("usageQuota").document("daily");

  return db.runTransaction(async (tx) => {
    const snap = await tx.get(docRef);
    const current = normalizeQuotaDoc(userId, dateIso, snap.exists ? snap.data() : undefined);
    const dailyLimit = DAILY_BASE_QUOTA + current.bonusGraceCredits;
    const usedBefore = totalUsedOf(current);

    if (usedBefore >= dailyLimit) {
      return {
        allowed: false,
        effectiveModel: requestedModel,
        remaining: 0,
        dailyLimit,
        snapshot: current
      };
    }

    const usageRatio = usedBefore / Math.max(1, dailyLimit);
    const shouldUseLite = current.ecoLiteMode || usageRatio >= 0.8;
    const effectiveModel = shouldUseLite ? "gemini-3.5-flash-lite" : requestedModel;

    const updated = applyFeatureDelta(current, feature, 1);
    tx.set(docRef, {
      ...updated,
      updatedAt: FieldValue.serverTimestamp()
    });

    const remaining = Math.max(0, dailyLimit - totalUsedOf(updated));
    return {
      allowed: true,
      effectiveModel,
      remaining,
      dailyLimit,
      snapshot: updated
    };
  });
}

/**
 * Atomically refunds 1 daily credit in Firestore if upstream Gemini execution fails or times out.
 */
export async function refundQuotaAtomically(
  db: Firestore,
  userId: string,
  feature: FeatureKey,
  dateIso: string = todayUtcIso()
): Promise<DailyQuotaDoc> {
  const docRef = db.collection("users").document(userId).collection("usageQuota").document("daily");

  return db.runTransaction(async (tx) => {
    const snap = await tx.get(docRef);
    const data = snap.exists ? snap.data() : undefined;
    // Never roll a newer UTC day backwards or create a blank doc on a stale midnight refund
    if (!data || data.dateIso !== dateIso) {
      return normalizeQuotaDoc(userId, dateIso, data);
    }
    const current = normalizeQuotaDoc(userId, dateIso, data);
    const refunded = applyFeatureDelta(current, feature, -1);
    tx.set(docRef, {
      ...refunded,
      updatedAt: FieldValue.serverTimestamp()
    });
    return refunded;
  });
}
