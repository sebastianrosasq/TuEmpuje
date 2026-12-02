export class HttpError extends Error {
  constructor(public status: number, public code: string, message: string) { super(message); }
}
export function configuration(message = "El servicio no está configurado") { return new HttpError(503, "service_unavailable", message); }
export function required(name: string): string {
  const value = Deno.env.get(name)?.trim();
  if (!value) throw configuration();
  return value;
}
export function identifier(value: unknown): string {
  if (typeof value !== "string" || !/^[A-Za-z0-9_-]{1,160}$/.test(value)) throw new HttpError(400, "invalid_id", "El identificador no es válido");
  return value;
}
export async function boundedJson(request: Request, maximum = 65_536): Promise<Record<string, unknown>> {
  if (Number(request.headers.get("content-length")) > maximum) throw new HttpError(413, "too_large", "La solicitud es demasiado grande");
  const reader = request.body?.getReader();
  if (!reader) return {};
  let size = 0; const chunks: Uint8Array[] = [];
  while (true) {
    const { value, done } = await reader.read(); if (done) break;
    size += value.length;
    if (size > maximum) { await reader.cancel(); throw new HttpError(413, "too_large", "La solicitud es demasiado grande"); }
    chunks.push(value);
  }
  const bytes = new Uint8Array(size); let offset = 0;
  for (const chunk of chunks) { bytes.set(chunk, offset); offset += chunk.length; }
  try {
    const text = new TextDecoder("utf-8", { fatal: true }).decode(bytes);
    const body = text.trim() ? JSON.parse(text) : {};
    if (!body || typeof body !== "object" || Array.isArray(body)) throw new Error();
    return body;
  } catch { throw new HttpError(400, "invalid_json", "La solicitud no tiene un formato válido"); }
}
