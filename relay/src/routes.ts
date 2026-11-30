import { HttpError, type Env } from "./env";

export type Meter = "gemini" | "plantnet";

/** Where an allowed relay path is forwarded, and how it is metered. */
export interface Route {
  upstream: URL;
  /** Extra headers carrying the provider key (never sent by the app). */
  headers: Record<string, string>;
  meter?: Meter;
  /** Expensive routes also check the caller's suspension flag. */
  checkSuspension: boolean;
}

const GEMINI_PATH = /^\/gemini\/v1beta\/models\/([A-Za-z0-9.\-]+):generateContent$/;
const PERENUAL_DETAILS_PATH = /^\/perenual\/species\/details\/(\d{1,9})$/;

function requireMethod(actual: string, expected: string): void {
  if (actual.toUpperCase() !== expected) throw new HttpError(405, "method_not_allowed");
}

/** Copies only the allow-listed query parameters; key-like params are dropped by omission. */
function copyParams(from: URL, to: URL, allowed: string[]): void {
  for (const name of allowed) {
    const value = from.searchParams.get(name);
    if (value !== null) to.searchParams.set(name, value);
  }
}

/**
 * Maps a relay request onto exactly one provider endpoint. Anything not listed
 * here is a 404, so the relay can never be used as an open proxy.
 */
export function resolveRoute(method: string, url: URL, env: Env): Route {
  const path = url.pathname;

  const gemini = GEMINI_PATH.exec(path);
  if (gemini) {
    requireMethod(method, "POST");
    const model = gemini[1];
    const allowed = (env.GEMINI_MODELS ?? "gemini-2.5-flash")
      .split(",")
      .map((m) => m.trim())
      .filter(Boolean);
    if (!allowed.includes(model)) throw new HttpError(404, "not_found");
    return {
      upstream: new URL(
        `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`,
      ),
      headers: { "x-goog-api-key": env.GEMINI_API_KEY },
      meter: "gemini",
      checkSuspension: true,
    };
  }

  if (path === "/plantnet/identify/all") {
    requireMethod(method, "POST");
    const base = (env.PLANTNET_BASE_URL ?? "https://my-api.plantnet.org/v2").replace(/\/+$/, "");
    const upstream = new URL(`${base}/identify/all`);
    copyParams(url, upstream, ["include-common-names", "lang", "nb-results"]);
    upstream.searchParams.set("api-key", env.PLANTNET_API_KEY);
    return { upstream, headers: {}, meter: "plantnet", checkSuspension: true };
  }

  if (path === "/perenual/species-list") {
    requireMethod(method, "GET");
    const upstream = new URL("https://perenual.com/api/species-list");
    copyParams(url, upstream, ["q"]);
    upstream.searchParams.set("key", env.PERENUAL_API_KEY);
    return { upstream, headers: {}, checkSuspension: false };
  }

  const details = PERENUAL_DETAILS_PATH.exec(path);
  if (details) {
    requireMethod(method, "GET");
    const upstream = new URL(`https://perenual.com/api/species/details/${details[1]}`);
    upstream.searchParams.set("key", env.PERENUAL_API_KEY);
    return { upstream, headers: {}, checkSuspension: false };
  }

  if (path === "/trefle/plants/search") {
    requireMethod(method, "GET");
    const upstream = new URL("https://trefle.io/api/v1/plants/search");
    copyParams(url, upstream, ["q"]);
    upstream.searchParams.set("token", env.TREFLE_API_KEY);
    return { upstream, headers: {}, checkSuspension: false };
  }

  throw new HttpError(404, "not_found");
}
