import { boundedJson, HttpError } from "./errors.ts";
import { requireSession, type Session } from "./firebase-auth.ts";

export function endpoint(handler: (session: Session, body: Record<string, unknown>) => Promise<unknown>, authOptions: Parameters<typeof requireSession>[1] = {}) {
  return async (request: Request): Promise<Response> => {
    const requestId = crypto.randomUUID();
    const origin = request.headers.get("origin");
    const allowed = (Deno.env.get("ALLOWED_WEB_ORIGINS") ?? "").split(",").map(value => value.trim()).filter(Boolean);
    const headers: Record<string, string> = { "content-type": "application/json", "cache-control": "no-store", "x-content-type-options": "nosniff" };
    if (origin && allowed.includes(origin)) Object.assign(headers, { "access-control-allow-origin": origin, "vary": "origin", "access-control-allow-headers": "authorization,apikey,content-type", "access-control-allow-methods": "POST,OPTIONS" });
    if (origin && !allowed.includes(origin)) return Response.json({ error: "origin_denied", message: "Origen no autorizado", requestId }, { status: 403, headers });
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers });
    if (request.method !== "POST") return Response.json({ error: "method_not_allowed", requestId }, { status: 405, headers });
    try {
      const session = await requireSession(request, authOptions);
      const body = await boundedJson(request);
      return Response.json(await handler(session, body), { headers });
    } catch (error) {
      const known = error instanceof HttpError ? error : new HttpError(503, "service_unavailable", "No se pudo completar la operación. Reintenta más tarde");
      // No JWT, credentials, CV text, prompts, or user profile are logged.
      console.error(JSON.stringify({ requestId, code: known.code, status: known.status }));
      return Response.json({ error: known.code, message: known.message, requestId }, { status: known.status, headers });
    }
  };
}
