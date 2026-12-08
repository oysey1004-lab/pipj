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

function applyCors(headers, origin, reqHeaders = null) {
  const allowOrigin = isAllowedOrigin(origin) ? origin : "https://pipj.ir";
  const reqAllowHeaders = reqHeaders ? reqHeaders.get("Access-Control-Request-Headers") : "";
  headers.set("Access-Control-Allow-Origin", allowOrigin);
  headers.set("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
  headers.set("Access-Control-Allow-Headers", reqAllowHeaders || "*");
  headers.set("Access-Control-Expose-Headers", "*");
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
      return new Response(JSON.stringify({ ok: true, service: "pipj-firebase-proxy" }), {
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

    const upstream = await fetch(targetUrl, init);
    const outHeaders = new Headers(upstream.headers);
    applyCors(outHeaders, origin);

    return new Response(upstream.body, {
      status: upstream.status,
      statusText: upstream.statusText,
      headers: outHeaders
    });
  }
};
