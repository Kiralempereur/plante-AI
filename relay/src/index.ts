import { authenticate, verifyFirebaseToken, type TokenVerifier } from "./auth";
import { HttpError, type Env } from "./env";
import { consume, D1QuotaStore, type QuotaStore } from "./quota";
import { resolveRoute } from "./routes";
import { isSuspended } from "./suspension";

/** Largest request body forwarded (four compressed photos fit comfortably). */
export const MAX_BODY_BYTES = 15 * 1024 * 1024;

export interface Deps {
  verify: TokenVerifier;
  quota: (env: Env) => QuotaStore;
  fetch: typeof fetch;
  now: () => Date;
}

function json(body: unknown, status: number): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "content-type": "application/json; charset=utf-8" },
  });
}

/** Short, non-reversible tag for logs so a user's uid never appears in clear. */
async function shortHash(value: string): Promise<string> {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return [...new Uint8Array(digest).slice(0, 4)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

export function createHandler(deps: Deps) {
  return async function handle(request: Request, env: Env): Promise<Response> {
    const started = Date.now();
    const url = new URL(request.url);
    let status = 500;
    let user = "-";

    try {
      if (env.RELAY_ENABLED === "false") throw new HttpError(503, "disabled");
      if (url.pathname === "/health" && request.method === "GET") {
        status = 200;
        return json({ ok: true }, 200);
      }

      const route = resolveRoute(request.method, url, env);

      const length = Number(request.headers.get("content-length") ?? "0");
      if (length > MAX_BODY_BYTES) throw new HttpError(413, "payload_too_large");

      const caller = await authenticate(request, url, env, deps.verify);
      user = caller.dev ? "dev" : await shortHash(caller.uid);

      if (
        route.checkSuspension &&
        (await isSuspended(caller, env.FIREBASE_PROJECT_ID, deps.fetch, deps.now().getTime()))
      ) {
        throw new HttpError(403, "suspended");
      }

      if (route.meter && !caller.dev) {
        await consume(deps.quota(env), caller, route.meter, env, deps.now());
      }

      // Only the body's own type travels upstream; the app's Authorization
      // header (its Firebase token) is never forwarded to a provider.
      const headers = new Headers(route.headers);
      const contentType = request.headers.get("content-type");
      if (contentType) headers.set("content-type", contentType);
      headers.set("accept", request.headers.get("accept") ?? "application/json");

      const hasBody = request.method !== "GET" && request.method !== "HEAD";
      const upstream = await deps.fetch(route.upstream.toString(), {
        method: request.method,
        headers,
        body: hasBody ? request.body : undefined,
      });

      status = upstream.status;
      const out = new Headers();
      const upstreamType = upstream.headers.get("content-type");
      if (upstreamType) out.set("content-type", upstreamType);
      return new Response(upstream.body, { status: upstream.status, headers: out });
    } catch (error) {
      if (error instanceof HttpError) {
        status = error.status;
        return json({ error: error.code, ...error.extra }, error.status);
      }
      status = 502;
      return json({ error: "upstream_unreachable" }, 502);
    } finally {
      // Never log query strings (they carry provider keys), bodies or tokens.
      console.log(
        JSON.stringify({
          route: url.pathname.split("/")[1] || "/",
          status,
          ms: Date.now() - started,
          user,
        }),
      );
    }
  };
}

export default {
  fetch: createHandler({
    verify: verifyFirebaseToken,
    quota: (env) => new D1QuotaStore(env.USAGE_DB),
    fetch: (input, init) => fetch(input, init),
    now: () => new Date(),
  }),
} satisfies ExportedHandler<Env>;
