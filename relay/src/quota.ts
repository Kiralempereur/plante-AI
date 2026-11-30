import type { Caller } from "./auth";
import { HttpError, intVar, type Env } from "./env";
import type { Meter } from "./routes";

/** Atomic daily counters. Returns the value after incrementing. */
export interface QuotaStore {
  increment(day: string, subject: string, bucket: Meter): Promise<number>;
}

export class D1QuotaStore implements QuotaStore {
  constructor(private readonly db: D1Database) {}

  async increment(day: string, subject: string, bucket: Meter): Promise<number> {
    const row = await this.db
      .prepare(
        `INSERT INTO usage (day, subject, bucket, n) VALUES (?1, ?2, ?3, 1)
         ON CONFLICT (day, subject, bucket) DO UPDATE SET n = n + 1
         RETURNING n`,
      )
      .bind(day, subject, bucket)
      .first<{ n: number }>();
    return row?.n ?? 1;
  }
}

const GLOBAL_SUBJECT = "*";

export function limitsFor(env: Env, meter: Meter, anonymous: boolean): { user: number; global: number } {
  if (meter === "gemini") {
    return {
      user: anonymous ? intVar(env.QUOTA_GUEST_GEMINI, 15) : intVar(env.QUOTA_USER_GEMINI, 60),
      global: intVar(env.GLOBAL_DAILY_GEMINI, 200),
    };
  }
  return {
    user: anonymous ? intVar(env.QUOTA_GUEST_PLANTNET, 10) : intVar(env.QUOTA_USER_PLANTNET, 40),
    global: intVar(env.GLOBAL_DAILY_PLANTNET, 450),
  };
}

/**
 * Counts one call against the caller's and the global daily budget, before the
 * request is forwarded. The user counter is checked first so a user who is over
 * their own limit does not eat into the shared budget.
 */
export async function consume(
  store: QuotaStore,
  caller: Caller,
  meter: Meter,
  env: Env,
  now: Date,
): Promise<void> {
  const day = now.toISOString().slice(0, 10);
  const limits = limitsFor(env, meter, caller.anonymous);

  const used = await store.increment(day, caller.uid, meter);
  if (used > limits.user) throw new HttpError(429, "quota_exceeded", { scope: "user" });

  const globalUsed = await store.increment(day, GLOBAL_SUBJECT, meter);
  if (globalUsed > limits.global) throw new HttpError(429, "quota_exceeded", { scope: "global" });
}
