import { createRemoteJWKSet, jwtVerify, type JWTVerifyGetKey } from "jose";
import { HttpError, type Env } from "./env";

/** Google's public keys for Firebase ID tokens; cached per isolate by jose. */
const FIREBASE_JWKS = createRemoteJWKSet(
  new URL("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com"),
);

export interface Caller {
  uid: string;
  /** Firebase anonymous sign-in, i.e. a guest without an account. */
  anonymous: boolean;
  /** The caller's own ID token, reused to read their Firestore profile. */
  token: string;
  /** Local development caller (no token check, no quota). */
  dev?: boolean;
}

export type TokenVerifier = (token: string, projectId: string) => Promise<Caller>;

/** Verifies a Firebase ID token: RS256 signature, issuer, audience and expiry. */
export async function verifyFirebaseToken(
  token: string,
  projectId: string,
  keys: JWTVerifyGetKey = FIREBASE_JWKS,
): Promise<Caller> {
  const { payload } = await jwtVerify(token, keys, {
    issuer: `https://securetoken.google.com/${projectId}`,
    audience: projectId,
    algorithms: ["RS256"],
  });
  if (!payload.sub) throw new Error("token without subject");
  const firebase = payload.firebase as { sign_in_provider?: string } | undefined;
  return { uid: payload.sub, anonymous: firebase?.sign_in_provider === "anonymous", token };
}

const DEV_HOSTS = new Set(["localhost", "127.0.0.1", "10.0.2.2"]);

/**
 * Resolves the caller from the Authorization header. The development bypass only
 * applies to requests addressed to a local host, so a deployed relay can never be
 * opened by mistake even if the flag is left on.
 */
export async function authenticate(
  request: Request,
  url: URL,
  env: Env,
  verify: TokenVerifier,
): Promise<Caller> {
  if (env.DEV_ALLOW_UNAUTHENTICATED === "true" && DEV_HOSTS.has(url.hostname)) {
    return { uid: "dev", anonymous: false, token: "", dev: true };
  }
  const header = request.headers.get("authorization") ?? "";
  const match = /^Bearer\s+(\S+)$/i.exec(header);
  if (!match) throw new HttpError(401, "missing_token");
  if (!env.FIREBASE_PROJECT_ID) throw new HttpError(500, "relay_misconfigured");
  try {
    return await verify(match[1], env.FIREBASE_PROJECT_ID);
  } catch {
    throw new HttpError(401, "invalid_token");
  }
}
