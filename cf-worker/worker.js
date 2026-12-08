const ROUTES = [
  { prefix: "/firestore/", target: "https://firestore.googleapis.com/" },
  { prefix: "/identitytoolkit/", target: "https://identitytoolkit.googleapis.com/" },
  { prefix: "/securetoken/", target: "https://securetoken.googleapis.com/" },
  { prefix: "/gstatic/", target: "https://www.gstatic.com/" },
  { prefix: "/__/auth/", target: "https://gen-lang-client-0350100910.firebaseapp.com/__/auth/" },
  { prefix: "/__/firebase/", target: "https://gen-lang-client-0350100910.firebaseapp.com/__/firebase/" }
];

function isAllowedOrigin(origin) {
  if (!origin) return false;
  return (
    origin === "https://pipj.ir" ||
    origin === "https://www.pipj.ir" ||
    origin === "https://oysey1004-lab.github.io" ||
    /^http:\/\/(localhost|127\.0\.0\.1)(:\d+)?$/.test(origin)
  );
}

const DEFAULT_ALLOW_HEADERS = [
  "authorization",
  "cache-control",
  "content-type",
  "pragma",
  "x-client-data",
  "x-client-version",
  "x-firebase-client",
  "x-firebase-gmpid",
  "x-firebase-locale",
  "x-goog-api-client",
  "x-goog-request-params",
  "x-http-method-override",
  "x-http-session-id"
];

const DEFAULT_EXPOSE_HEADERS = [
  "content-length",
  "content-type",
  "date",
  "x-client-wire-protocol",
  "x-goog-api-client",
  "x-http-session-id"
];

function mergeHeaderList(existingRaw, defaults) {
  const seen = new Set();
  const out = [];
  const add = (val) => {
    if (!val) return;
    for (const part of String(val).split(",")) {
      const clean = part.trim();
      if (!clean || clean === "*") continue;
      const lower = clean.toLowerCase();
      if (!seen.has(lower)) {
        seen.add(lower);
        out.push(clean);
      }
    }
  };
  add(existingRaw);
  for (const d of defaults) add(d);
  return out.join(", ");
}

function applyCors(headers, origin, reqHeaders = null) {
  const allowOrigin = isAllowedOrigin(origin) ? origin : "https://oysey1004-lab.github.io";
  const reqAllowHeaders = reqHeaders ? reqHeaders.get("Access-Control-Request-Headers") : "";
  const upstreamExpose = headers.get("Access-Control-Expose-Headers") || "";

  headers.set("Access-Control-Allow-Origin", allowOrigin);
  headers.set("Access-Control-Allow-Credentials", "true");
  headers.set("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
  headers.set("Access-Control-Allow-Headers", mergeHeaderList(reqAllowHeaders, DEFAULT_ALLOW_HEADERS));
  headers.set("Access-Control-Expose-Headers", mergeHeaderList(upstreamExpose, DEFAULT_EXPOSE_HEADERS));
  headers.set("Access-Control-Max-Age", "86400");
  headers.set("Vary", "Origin");
}

export default {
  async fetch(request) {
    const url = new URL(request.url);
    const origin = request.headers.get("Origin") || "";

    if (request.method === "OPTIONS") {
      const h = new Headers();
      applyCors(h, origin, request.headers);
      return new Response(null, { status: 204, headers: h });
    }

    if (url.pathname === "/health" || url.pathname === "/") {
      const h = new Headers({ "Content-Type": "application/json; charset=utf-8" });
      applyCors(h, origin);
      return new Response(JSON.stringify({ ok: true, service: "pipj-firebase-proxy", version: 2 }), {
        status: 200,
        headers: h
      });
    }

    const match = ROUTES.find((r) => url.pathname.startsWith(r.prefix));
    if (!match) {
      const h = new Headers({ "Content-Type": "application/json; charset=utf-8" });
      applyCors(h, origin);
      return new Response(JSON.stringify({ error: "Not found" }), { status: 404, headers: h });
    }

    const restPath = url.pathname.slice(match.prefix.length);
    const targetUrl = match.target + restPath + url.search;

    const fwdHeaders = new Headers();
    for (const [k, v] of request.headers.entries()) {
      const lk = k.toLowerCase();
      if (
        lk === "host" ||
        lk.startsWith("cf-") ||
        lk === "x-forwarded-for" ||
        lk === "x-real-ip" ||
        lk === "content-length"
      ) {
        continue;
      }
      fwdHeaders.set(k, v);
    }

    const init = {
      method: request.method,
      headers: fwdHeaders,
      redirect: "follow"
    };
    if (request.method !== "GET" && request.method !== "HEAD") {
      init.body = request.body;
    }

    try {
      const upstream = await fetch(targetUrl, init);
      const outHeaders = new Headers(upstream.headers);
      applyCors(outHeaders, origin, request.headers);

      return new Response(upstream.body, {
        status: upstream.status,
        statusText: upstream.statusText,
        headers: outHeaders
      });
    } catch (err) {
      const h = new Headers({ "Content-Type": "application/json; charset=utf-8" });
      applyCors(h, origin, request.headers);
      return new Response(
        JSON.stringify({ error: "Upstream fetch failed", detail: err?.message || String(err) }),
        { status: 502, headers: h }
      );
    }
  }
};
