import type { Caller } from "./auth";

const CACHE_MS = 5 * 60 * 1000;
const cache = new Map<string, { suspended: boolean; at: number }>();

/** Test hook: forget cached suspension lookups. */
export function clearSuspensionCache(): void {
  cache.clear();
}

/**
 * Reads `users/{uid}.suspended` through the Firestore REST API using the caller's
 * own ID token (the security rules let a user read their own profile), so the
 * relay needs no Firebase service-account secret. Guests have no profile.
 * Any lookup failure lets the request through: the goal is never to block by mistake.
 */
export async function isSuspended(
  caller: Caller,
  projectId: string,
  fetchFn: typeof fetch,
  now: number,
): Promise<boolean> {
  if (caller.anonymous || caller.dev) return false;

  const hit = cache.get(caller.uid);
  if (hit && now - hit.at < CACHE_MS) return hit.suspended;

  try {
    const url =
      `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(projectId)}` +
      `/databases/(default)/documents/users/${encodeURIComponent(caller.uid)}`;
    const response = await fetchFn(url, { headers: { Authorization: `Bearer ${caller.token}` } });
    if (!response.ok) return false;
    const doc = (await response.json()) as {
      fields?: { suspended?: { booleanValue?: boolean } };
    };
    const suspended = doc.fields?.suspended?.booleanValue === true;
    cache.set(caller.uid, { suspended, at: now });
    return suspended;
  } catch {
    return false;
  }
}
