import { googleRequest, projectId } from "./google.ts";
import { configuration, HttpError } from "./errors.ts";

type Field = { nullValue?: null; stringValue?: string; integerValue?: string; doubleValue?: number; booleanValue?: boolean; timestampValue?: string;
  arrayValue?: { values?: Field[] }; mapValue?: { fields?: Record<string, Field> } };
export type Document = { name: string; fields?: Record<string, Field>; updateTime?: string };
export type Row = { path: string; data: Record<string, unknown>; updateTime?: string };
export function databaseName() { return `projects/${projectId()}/databases/(default)`; }
export function documentName(path: string) {
  const segments = path.split("/");
  if (!segments.length || segments.some(value => !value || value === "." || value === "..")) throw new HttpError(400, "invalid_path", "La ruta no es válida");
  return `${databaseName()}/documents/${segments.map(encodeURIComponent).join("/")}`;
}
function decode(field: Field): unknown {
  if ("nullValue" in field) return null;
  if ("stringValue" in field) return field.stringValue;
  if ("integerValue" in field) return Number(field.integerValue);
  if ("doubleValue" in field) return field.doubleValue;
  if ("booleanValue" in field) return field.booleanValue;
  if ("timestampValue" in field) return field.timestampValue;
  if (field.arrayValue) return (field.arrayValue.values ?? []).map(decode);
  if (field.mapValue) return decodeFields(field.mapValue.fields ?? {});
  return null;
}
function decodeFields(fields: Record<string, Field>): Record<string, unknown> { return Object.fromEntries(Object.entries(fields).map(([key, value]) => [key, decode(value)])); }
function row(doc: Document): Row { return { path: doc.name.split("/documents/")[1], data: decodeFields(doc.fields ?? {}), updateTime: doc.updateTime }; }
export function encode(value: unknown): Field {
  if (value === null) return { nullValue: null };
  if (typeof value === "string") return { stringValue: value };
  if (typeof value === "boolean") return { booleanValue: value };
  if (typeof value === "number" && Number.isFinite(value)) return Number.isInteger(value) ? { integerValue: String(value) } : { doubleValue: value };
  if (value instanceof Date) return { timestampValue: value.toISOString() };
  if (Array.isArray(value)) return { arrayValue: { values: value.map(encode) } };
  if (value && typeof value === "object") return { mapValue: { fields: fields(value as Record<string, unknown>) } };
  throw new HttpError(400, "invalid_value", "Hay un valor no válido");
}
function fields(data: Record<string, unknown>): Record<string, Field> { return Object.fromEntries(Object.entries(data).map(([key, value]) => [key, encode(value)])); }
export async function getDocument(path: string, transaction?: string): Promise<Row | null> {
  const suffix = transaction ? `?transaction=${encodeURIComponent(transaction)}` : "";
  const response = await googleRequest(`https://firestore.googleapis.com/v1/${documentName(path)}${suffix}`);
  if (response.status === 404) return null;
  if (!response.ok) throw configuration("No se pudo consultar la información autorizada");
  return row(await response.json());
}
export async function listDocuments(path: string, limit = 100, pageToken?: string): Promise<{ rows: Row[]; next?: string }> {
  const params = new URLSearchParams({ pageSize: String(Math.min(limit, 100)) }); if (pageToken) params.set("pageToken", pageToken);
  const response = await googleRequest(`https://firestore.googleapis.com/v1/${documentName(path)}?${params}`);
  if (!response.ok) throw configuration();
  const data = await response.json(); return { rows: (data.documents ?? []).map(row), next: data.nextPageToken };
}
export function updateWrite(path: string, data: Record<string, unknown>, precondition?: { exists?: boolean; updateTime?: string }) {
  return { update: { name: documentName(path), fields: fields(data) }, ...(precondition ? { currentDocument: precondition } : {}) };
}
export function patchWrite(path: string, data: Record<string, unknown>) { return { ...updateWrite(path, data), updateMask: { fieldPaths: Object.keys(data) } }; }
export async function commit(writes: unknown[], transaction?: string) {
  if (writes.length > 400) throw new HttpError(400, "too_many_writes", "La operación es demasiado grande");
  const response = await googleRequest(`https://firestore.googleapis.com/v1/${databaseName()}/documents:commit`, { method: "POST", body: JSON.stringify({ writes, ...(transaction ? { transaction } : {}) }) });
  if (response.status === 409) throw new HttpError(409, "conflict", "La información cambió. Vuelve a intentarlo");
  if (!response.ok) throw configuration("No se confirmó el guardado");
  return response.json();
}
export async function beginTransaction(): Promise<string> {
  const response = await googleRequest(`https://firestore.googleapis.com/v1/${databaseName()}/documents:beginTransaction`, { method: "POST", body: "{}" });
  if (!response.ok) throw configuration();
  return (await response.json()).transaction;
}

export async function queryDocuments(collection: string, field: string, value: string, limit = 25, group = false): Promise<Row[]> {
  if (![collection, field].every(value => /^[A-Za-z][A-Za-z0-9_]*$/.test(value))) throw new HttpError(400, "invalid_query", "Consulta no válida");
  const response = await googleRequest(`https://firestore.googleapis.com/v1/${databaseName()}/documents:runQuery`, { method: "POST", body: JSON.stringify({ structuredQuery: {
    from: [{ collectionId: collection, allDescendants: group }], where: { fieldFilter: { field: { fieldPath: field }, op: "EQUAL", value: encode(value) } }, limit,
  } }) });
  if (!response.ok) throw configuration("No se pudo consultar el recorrido de eliminación");
  const results = await response.json(); return results.filter((item: { document?: Document }) => item.document).map((item: { document: Document }) => row(item.document));
}

export async function childCollections(path: string): Promise<string[]> {
  const names: string[] = []; let token: string | undefined;
  do {
    const response = await googleRequest(`https://firestore.googleapis.com/v1/${documentName(path)}:listCollectionIds`, { method: "POST", body: JSON.stringify({ pageSize: 100, ...(token ? { pageToken: token } : {}) }) });
    if (!response.ok) throw configuration();
    const data = await response.json(); names.push(...(data.collectionIds ?? [])); token = data.nextPageToken;
  } while (token);
  return names;
}
