/**
 * GOBLE Cloudflare Worker Proxy
 *
 * Security design:
 *  - GEMINI_API_KEY lives exclusively in Cloudflare Secrets (Settings -> Variables and Secrets).
 *  - Every API request (except /health) requires a valid Bearer / X-Activation-Token header.
 *  - Daily per-token rate limiting via optional KV namespace (GOBLE_QUOTA) or in-memory fallback.
 *  - Streams Gemini SSE responses directly to the Android client via OkHttp EventSource / stream reader.
 *  - Never logs secrets, tokens, or message bodies.
 */

export interface Env {
  GEMINI_API_KEY?: string;
  ACTIVATION_TOKENS?: string;
  DEFAULT_MODEL?: string;
  DAILY_LIMIT?: string;
  GOBLE_QUOTA?: KVNamespace;
  LATEST_VERSION_CODE?: string;
  LATEST_VERSION_NAME?: string;
  MIN_VERSION_CODE?: string;
  UPDATE_URL?: string;
  RELEASE_NOTES?: string;
}

const memoryCounters = new Map<string, number>();

const ALLOWED_MODELS = new Set([
  "gemini-2.5-flash",
  "gemini-2.5-flash-lite",
  "gemini-2.5-pro",
  "gemini-2.0-flash",
]);

function jsonResponse(body: Record<string, unknown>, status = 200, extraHeaders?: HeadersInit): Response {
  const headers = new Headers({
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff",
  });
  if (extraHeaders) {
    new Headers(extraHeaders).forEach((v, k) => headers.set(k, v));
  }
  return new Response(JSON.stringify(body), { status, headers });
}

function timingSafeEquals(a: string, b: string): boolean {
  const enc = new TextEncoder();
  const ab = enc.encode(a);
  const bb = enc.encode(b);
  if (ab.length !== bb.length) return false;
  let diff = 0;
  for (let i = 0; i < ab.length; i++) {
    diff |= ab[i] ^ bb[i];
  }
  return diff === 0;
}

function extractToken(request: Request): string | null {
  const auth = request.headers.get("Authorization");
  if (auth && auth.startsWith("Bearer ")) {
    const t = auth.slice(7).trim();
    if (t.length > 0) return t;
  }
  const alt = request.headers.get("X-Activation-Token")?.trim();
  return alt && alt.length > 0 ? alt : null;
}

function isTokenValid(token: string, env: Env): boolean {
  const raw = env.ACTIVATION_TOKENS?.trim();
  if (!raw) return false;
  const list = raw
    .split(",")
    .map((s) => s.trim())
    .filter((s) => s.length > 0);
  let matched = false;
  for (const candidate of list) {
    if (timingSafeEquals(token, candidate)) {
      matched = true;
    }
  }
  return matched;
}

async function tokenHashPrefix(token: string): Promise<string> {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(token));
  return Array.from(new Uint8Array(digest))
    .slice(0, 8)
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function utcDayKey(): string {
  return new Date().toISOString().slice(0, 10);
}

async function getUsage(env: Env, key: string): Promise<number> {
  if (env.GOBLE_QUOTA) {
    const v = await env.GOBLE_QUOTA.get(key);
    return v ? parseInt(v, 10) || 0 : 0;
  }
  return memoryCounters.get(key) ?? 0;
}

async function incrementUsage(env: Env, key: string, current: number): Promise<number> {
  const next = current + 1;
  if (env.GOBLE_QUOTA) {
    await env.GOBLE_QUOTA.put(key, String(next), { expirationTtl: 60 * 60 * 30 });
  } else {
    memoryCounters.set(key, next);
  }
  return next;
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    const dailyLimit = Math.max(1, parseInt(env.DAILY_LIMIT ?? "40", 10) || 40);
    const hasKey = Boolean(env.GEMINI_API_KEY && env.GEMINI_API_KEY.trim().length > 0);
    const hasTokens = Boolean(env.ACTIVATION_TOKENS && env.ACTIVATION_TOKENS.trim().length > 0);
    const defaultModel = env.DEFAULT_MODEL?.trim() || "gemini-2.5-flash";

    // CORS preflight (strict minimal headers)
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204 });
    }

    // 1. Health endpoint (never exposes any secret value)
    if (url.pathname === "/health" && request.method === "GET") {
      let remaining: number | undefined;
      const token = extractToken(request);
      if (token && hasTokens && isTokenValid(token, env)) {
        const key = `q:${utcDayKey()}:${await tokenHashPrefix(token)}`;
        const used = await getUsage(env, key);
        remaining = Math.max(0, dailyLimit - used);
      }

      return jsonResponse({
        ok: hasKey && hasTokens,
        configured: hasKey && hasTokens,
        hasKey,
        hasTokens,
        model: defaultModel,
        dailyLimit,
        ...(remaining !== undefined ? { remaining } : {}),
        message: !hasKey
          ? "الخادم لم يُجهّز بعد"
          : !hasTokens
            ? "لم يتم إعداد رموز التفعيل بعد"
            : "الخادم جاهز",
      }, 200);
    }

    // 1b. Public app version endpoint (safe metadata only, never exposes secrets)
    if (url.pathname === "/version" && request.method === "GET") {
      const latestVersionCode = Math.max(0, parseInt(env.LATEST_VERSION_CODE ?? "0", 10) || 0);
      const minVersionCode = Math.max(0, parseInt(env.MIN_VERSION_CODE ?? "0", 10) || 0);
      const latestVersionName = env.LATEST_VERSION_NAME?.trim() || "";
      const rawUrl = env.UPDATE_URL?.trim() || "";
      const updateUrl = rawUrl.startsWith("https://") ? rawUrl : "";
      const releaseNotes = env.RELEASE_NOTES?.trim() || "";
      return jsonResponse({
        configured: latestVersionCode > 0 && updateUrl.length > 0,
        latestVersionCode,
        latestVersionName,
        minVersionCode,
        updateUrl,
        releaseNotes,
      }, 200);
    }

    // 2. Reject any unknown route
    if (url.pathname !== "/v1/chat/stream" || request.method !== "POST") {
      return jsonResponse({ error: "not_found", message: "المسار غير موجود" }, 404);
    }

    // 3. Verify server secret key exists
    if (!hasKey) {
      return jsonResponse(
        { error: "server_not_configured", message: "الخادم لم يُجهّز بعد" },
        503,
      );
    }

    // 4. Require & validate activation token
    const token = extractToken(request);
    if (!token || !hasTokens || !isTokenValid(token, env)) {
      return jsonResponse(
        { error: "unauthorized", message: "رمز التفعيل مطلوب أو غير صالح" },
        401,
      );
    }

    // 5. Enforce daily per-token limit
    const quotaKey = `q:${utcDayKey()}:${await tokenHashPrefix(token)}`;
    const used = await getUsage(env, quotaKey);
    if (used >= dailyLimit) {
      return jsonResponse(
        { error: "daily_limit_exceeded", message: "وصلت للحد اليومي للطلبات", remaining: 0 },
        429,
        { "X-Remaining-Quota": "0" },
      );
    }

    // 6. Validate request JSON payload
    let body: {
      model?: string;
      systemInstruction?: string;
      contents?: Array<{ role: string; parts: Array<Record<string, unknown>> }>;
      webSearch?: boolean;
      maxOutputTokens?: number;
      temperature?: number;
    };
    try {
      body = await request.json();
    } catch {
      return jsonResponse({ error: "bad_request", message: "صيغة الطلب غير صالحة" }, 400);
    }

    if (!Array.isArray(body.contents) || body.contents.length === 0) {
      return jsonResponse({ error: "bad_request", message: "الرسائل مطلوبة" }, 400);
    }

    const requestedModel = body.model?.trim() || defaultModel;
    const model = ALLOWED_MODELS.has(requestedModel) ? requestedModel : defaultModel;

    const generationConfig: Record<string, unknown> = {
      temperature: typeof body.temperature === "number" ? Math.min(2, Math.max(0, body.temperature)) : 0.7,
      maxOutputTokens:
        typeof body.maxOutputTokens === "number"
          ? Math.min(8192, Math.max(128, Math.floor(body.maxOutputTokens)))
          : 4096,
    };

    // Cut time-to-first-token drastically on Flash / Flash-Lite models by skipping hidden thinking tokens
    if (model === "gemini-2.5-flash" || model === "gemini-2.5-flash-lite") {
      generationConfig.thinkingConfig = { thinkingBudget: 0 };
    }

    const geminiPayload: Record<string, unknown> = {
      contents: body.contents,
      generationConfig,
    };

    if (body.systemInstruction && body.systemInstruction.trim().length > 0) {
      geminiPayload.systemInstruction = {
        parts: [{ text: body.systemInstruction.trim() }],
      };
    }

    // Optional Google Search grounding only when explicitly requested
    if (body.webSearch === true) {
      geminiPayload.tools = [{ google_search: {} }];
    }

    const upstreamUrl = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(
      model,
    )}:streamGenerateContent?alt=sse`;

    let upstream: Response;
    try {
      upstream = await fetch(upstreamUrl, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "x-goog-api-key": env.GEMINI_API_KEY!,
        },
        body: JSON.stringify(geminiPayload),
      });
    } catch {
      return jsonResponse(
        { error: "upstream_unreachable", message: "تعذر الاتصال بمزود النموذج" },
        502,
      );
    }

    if (!upstream.ok || !upstream.body) {
      const errStatus = upstream.status === 429 ? 429 : 502;
      return jsonResponse(
        {
          error: "upstream_error",
          status: upstream.status,
          message: upstream.status === 429 ? "تجاوزت حصة المزود مؤقتاً" : "تعذر الحصول على رد من النموذج",
        },
        errStatus,
      );
    }

    const after = await incrementUsage(env, quotaKey, used);
    const remaining = Math.max(0, dailyLimit - after);

    // Pipe SSE stream directly to client
    return new Response(upstream.body, {
      status: 200,
      headers: {
        "Content-Type": "text/event-stream; charset=utf-8",
        "Cache-Control": "no-cache, no-transform",
        "X-Accel-Buffering": "no",
        Connection: "keep-alive",
        "X-Remaining-Quota": String(remaining),
        "X-Model-Used": model,
      },
    });
  },
};
