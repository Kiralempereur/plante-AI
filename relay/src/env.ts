/** Bindings and variables available to the Worker (see wrangler.toml). */
export interface Env {
  // Secrets — set with `wrangler secret put`, never committed.
  GEMINI_API_KEY: string;
  PLANTNET_API_KEY: string;
  PERENUAL_API_KEY: string;
  TREFLE_API_KEY: string;
  FIREBASE_PROJECT_ID: string;

  // Plain configuration.
  RELAY_ENABLED?: string;
  GEMINI_MODELS?: string;
  PLANTNET_BASE_URL?: string;
  QUOTA_GUEST_GEMINI?: string;
  QUOTA_GUEST_PLANTNET?: string;
  QUOTA_USER_GEMINI?: string;
  QUOTA_USER_PLANTNET?: string;
  GLOBAL_DAILY_GEMINI?: string;
  GLOBAL_DAILY_PLANTNET?: string;
  DEV_ALLOW_UNAUTHENTICATED?: string;

  USAGE_DB: D1Database;
}

/** An error that maps directly to an HTTP response for the app. */
export class HttpError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    readonly extra: Record<string, string> = {},
  ) {
    super(code);
  }
}

/** Reads a positive integer variable, falling back to [fallback]. */
export function intVar(value: string | undefined, fallback: number): number {
  const n = Number.parseInt(value ?? "", 10);
  return Number.isFinite(n) && n >= 0 ? n : fallback;
}
