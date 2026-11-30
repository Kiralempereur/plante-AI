import { beforeAll, beforeEach, describe, expect, it } from "vitest";
import { createLocalJWKSet, exportJWK, generateKeyPair, SignJWT, type JWK, type KeyLike } from "jose";
import { verifyFirebaseToken } from "../src/auth";
import type { Env } from "../src/env";
import { createHandler, MAX_BODY_BYTES } from "../src/index";
import type { QuotaStore } from "../src/quota";
import { clearSuspensionCache } from "../src/suspension";

const PROJECT = "plantia-test";
const RELAY = "https://plantia-relay.example.workers.dev";

let privateKey: KeyLike;
let jwks: ReturnType<typeof createLocalJWKSet>;

beforeAll(async () => {
  const pair = await generateKeyPair("RS256");
  privateKey = pair.privateKey;
  const jwk: JWK = { ...(await exportJWK(pair.publicKey)), kid: "test-key", alg: "RS256" };
  jwks = createLocalJWKSet({ keys: [jwk] });
});

async function token(opts: { uid?: string; provider?: string; project?: string; expiresIn?: string } = {}) {
  const project = opts.project ?? PROJECT;
  return new SignJWT({ firebase: { sign_in_provider: opts.provider ?? "password" } })
    .setProtectedHeader({ alg: "RS256", kid: "test-key" })
    .setIssuer(`https://securetoken.google.com/${project}`)
    .setAudience(project)
    .setSubject(opts.uid ?? "user-1")
    .setIssuedAt()
    .setExpirationTime(opts.expiresIn ?? "1h")
    .sign(privateKey);
}

class MemoryQuota implements QuotaStore {
  counts = new Map<string, number>();
  async increment(day: string, subject: string, bucket: string): Promise<number> {
    const key = `${day}|${subject}|${bucket}`;
    const n = (this.counts.get(key) ?? 0) + 1;
    this.counts.set(key, n);
    return n;
  }
}

interface Call {
  url: string;
  init?: RequestInit;
}

function baseEnv(overrides: Partial<Env> = {}): Env {
  return {
    GEMINI_API_KEY: "gemini-secret",
    PLANTNET_API_KEY: "plantnet-secret",
    PERENUAL_API_KEY: "perenual-secret",
    TREFLE_API_KEY: "trefle-secret",
    FIREBASE_PROJECT_ID: PROJECT,
    RELAY_ENABLED: "true",
    GEMINI_MODELS: "gemini-2.5-flash",
    USAGE_DB: {} as D1Database,
    ...overrides,
  };
}

let calls: Call[];
let quota: MemoryQuota;
let suspendedUids: Set<string>;

function handler() {
  return createHandler({
    verify: (t, p) => verifyFirebaseToken(t, p, jwks),
    quota: () => quota,
    now: () => new Date("2026-11-30T12:00:00Z"),
    fetch: async (input, init) => {
      const url = String(input);
      calls.push({ url, init });
      if (url.startsWith("https://firestore.googleapis.com/")) {
        const uid = decodeURIComponent(url.split("/").pop() ?? "");
        return Response.json({ fields: { suspended: { booleanValue: suspendedUids.has(uid) } } });
      }
      return Response.json({ ok: true, upstream: url.split("?")[0] });
    },
  });
}

async function send(path: string, init: RequestInit & { auth?: string | null } = {}, env = baseEnv(), host = RELAY) {
  const headers = new Headers(init.headers);
  if (init.auth !== null) headers.set("authorization", `Bearer ${init.auth ?? (await token())}`);
  const request = new Request(`${host}${path}`, { ...init, headers });
  return handler()(request, env);
}

const providerCalls = () => calls.filter((c) => !c.url.startsWith("https://firestore.googleapis.com/"));

beforeEach(() => {
  calls = [];
  quota = new MemoryQuota();
  suspendedUids = new Set();
  clearSuspensionCache();
});

describe("authentication", () => {
  it("rejects a request without a token", async () => {
    const res = await send("/perenual/species-list?q=rosa", { auth: null });
    expect(res.status).toBe(401);
    expect(await res.json()).toEqual({ error: "missing_token" });
    expect(calls).toHaveLength(0);
  });

  it("rejects a token from another Firebase project", async () => {
    const res = await send("/perenual/species-list?q=rosa", { auth: await token({ project: "someone-else" }) });
    expect(res.status).toBe(401);
    expect(await res.json()).toEqual({ error: "invalid_token" });
  });

  it("rejects an expired token", async () => {
    const res = await send("/perenual/species-list?q=rosa", { auth: await token({ expiresIn: "-1m" }) });
    expect(res.status).toBe(401);
  });

  it("rejects a malformed token", async () => {
    const res = await send("/perenual/species-list?q=rosa", { auth: "not-a-jwt" });
    expect(res.status).toBe(401);
  });

  it("only honours the development bypass on a local host", async () => {
    const env = baseEnv({ DEV_ALLOW_UNAUTHENTICATED: "true" });
    const deployed = await send("/perenual/species-list?q=rosa", { auth: null }, env);
    expect(deployed.status).toBe(401);
    const local = await send("/perenual/species-list?q=rosa", { auth: null }, env, "http://10.0.2.2:8787");
    expect(local.status).toBe(200);
  });
});

describe("routing", () => {
  it("returns 404 for paths outside the allow-list", async () => {
    const res = await send("/anything/else");
    expect(res.status).toBe(404);
    expect(calls).toHaveLength(0);
  });

  it("returns 404 for a Gemini model that is not allowed", async () => {
    const res = await send("/gemini/v1beta/models/gemini-ultra:generateContent", { method: "POST", body: "{}" });
    expect(res.status).toBe(404);
  });

  it("returns 405 for the wrong method", async () => {
    const res = await send("/perenual/species-list?q=rosa", { method: "POST", body: "{}" });
    expect(res.status).toBe(405);
  });

  it("adds the Gemini key as a header and never forwards the app token", async () => {
    const res = await send("/gemini/v1beta/models/gemini-2.5-flash:generateContent?key=leak", {
      method: "POST",
      body: JSON.stringify({ contents: [] }),
      headers: { "content-type": "application/json" },
    });
    expect(res.status).toBe(200);
    const [call] = providerCalls();
    expect(call.url).toBe(
      "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent",
    );
    const headers = new Headers(call.init?.headers);
    expect(headers.get("x-goog-api-key")).toBe("gemini-secret");
    expect(headers.get("authorization")).toBeNull();
    expect(headers.get("content-type")).toBe("application/json");
  });

  it("injects provider keys and drops key-like params sent by the app", async () => {
    await send("/plantnet/identify/all?include-common-names=true&api-key=leak&evil=1", { method: "POST", body: "x" });
    await send("/perenual/species-list?q=monstera&key=leak");
    await send("/perenual/species/details/42?key=leak");
    await send("/trefle/plants/search?q=ficus&token=leak");

    const urls = providerCalls().map((c) => new URL(c.url));
    expect(urls[0].origin + urls[0].pathname).toBe("https://my-api.plantnet.org/v2/identify/all");
    expect(urls[0].searchParams.get("api-key")).toBe("plantnet-secret");
    expect(urls[0].searchParams.get("include-common-names")).toBe("true");
    expect(urls[0].searchParams.has("evil")).toBe(false);
    expect(urls[1].searchParams.get("key")).toBe("perenual-secret");
    expect(urls[1].searchParams.get("q")).toBe("monstera");
    expect(urls[2].pathname).toBe("/api/species/details/42");
    expect(urls[2].searchParams.get("key")).toBe("perenual-secret");
    expect(urls[3].searchParams.get("token")).toBe("trefle-secret");
    for (const url of urls) expect(url.toString()).not.toContain("leak");
  });

  it("refuses bodies over the size limit", async () => {
    const res = await send("/plantnet/identify/all", {
      method: "POST",
      body: "x",
      headers: { "content-length": String(MAX_BODY_BYTES + 1) },
    });
    expect(res.status).toBe(413);
  });
});

describe("quotas and kill switch", () => {
  it("stops a guest after their daily Gemini quota", async () => {
    const env = baseEnv({ QUOTA_GUEST_GEMINI: "2" });
    const guest = await token({ uid: "guest-1", provider: "anonymous" });
    const call = () =>
      send("/gemini/v1beta/models/gemini-2.5-flash:generateContent", { method: "POST", body: "{}", auth: guest }, env);
    expect((await call()).status).toBe(200);
    expect((await call()).status).toBe(200);
    const blocked = await call();
    expect(blocked.status).toBe(429);
    expect(await blocked.json()).toEqual({ error: "quota_exceeded", scope: "user" });
  });

  it("gives signed-in users their own, larger quota", async () => {
    const env = baseEnv({ QUOTA_GUEST_GEMINI: "1", QUOTA_USER_GEMINI: "3" });
    const user = await token({ uid: "user-9" });
    for (let i = 0; i < 3; i++) {
      const res = await send("/gemini/v1beta/models/gemini-2.5-flash:generateContent", { method: "POST", body: "{}", auth: user }, env);
      expect(res.status).toBe(200);
    }
  });

  it("enforces the global daily cap across users", async () => {
    const env = baseEnv({ GLOBAL_DAILY_PLANTNET: "1" });
    const first = await send("/plantnet/identify/all", { method: "POST", body: "x", auth: await token({ uid: "a" }) }, env);
    expect(first.status).toBe(200);
    const second = await send("/plantnet/identify/all", { method: "POST", body: "x", auth: await token({ uid: "b" }) }, env);
    expect(second.status).toBe(429);
    expect(await second.json()).toEqual({ error: "quota_exceeded", scope: "global" });
  });

  it("does not meter care-sheet lookups", async () => {
    const env = baseEnv({ QUOTA_USER_GEMINI: "0", QUOTA_USER_PLANTNET: "0" });
    const res = await send("/perenual/species-list?q=rosa", {}, env);
    expect(res.status).toBe(200);
  });

  it("returns 503 on every route when the relay is disabled", async () => {
    const res = await send("/perenual/species-list?q=rosa", {}, baseEnv({ RELAY_ENABLED: "false" }));
    expect(res.status).toBe(503);
    expect(await res.json()).toEqual({ error: "disabled" });
    expect(calls).toHaveLength(0);
  });
});

describe("suspension", () => {
  it("blocks a suspended account on AI routes", async () => {
    suspendedUids.add("bad-user");
    const res = await send("/gemini/v1beta/models/gemini-2.5-flash:generateContent", {
      method: "POST",
      body: "{}",
      auth: await token({ uid: "bad-user" }),
    });
    expect(res.status).toBe(403);
    expect(await res.json()).toEqual({ error: "suspended" });
    expect(providerCalls()).toHaveLength(0);
  });

  it("does not look up guests", async () => {
    await send("/gemini/v1beta/models/gemini-2.5-flash:generateContent", {
      method: "POST",
      body: "{}",
      auth: await token({ uid: "guest", provider: "anonymous" }),
    });
    expect(calls.some((c) => c.url.startsWith("https://firestore.googleapis.com/"))).toBe(false);
  });
});
