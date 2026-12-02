import { configuration, required } from "./errors.ts";

export async function storageAdmin(path: string, init: RequestInit = {}, missingAllowed = false): Promise<Response> {
  const base = required("SUPABASE_URL"); const key = required("SUPABASE_SERVICE_ROLE_KEY");
  const response = await fetch(`${base}${path}`, { ...init, signal: AbortSignal.timeout(15_000), headers: { "content-type": "application/json", apikey: key, authorization: `Bearer ${key}`, ...Object.fromEntries(new Headers(init.headers)) } });
  if (!response.ok && !(missingAllowed && response.status === 404)) throw configuration("No se pudo completar la limpieza de archivos privados");
  return response;
}
export async function lockStorage(uid: string) {
  await storageAdmin("/rest/v1/account_storage_locks", { method: "POST", headers: { Prefer: "resolution=merge-duplicates" }, body: JSON.stringify({ uid }) });
}
export async function removeFile(bucket: string, path: string) {
  if (!["application-cvs", "profile-photos", "career-certificates"].includes(bucket) || !/^[A-Za-z0-9_-]{1,128}\/[a-zA-Z0-9._/-]+$/.test(path) || path.split('/').some(part => !part || part === '.' || part === '..')) throw configuration("Ruta de archivo privado no válida");
  await storageAdmin(`/storage/v1/object/${bucket}`, { method: "DELETE", body: JSON.stringify({ prefixes: [path] }) }, true);
  if (bucket === "application-cvs") await storageAdmin(`/rest/v1/cv_shares?object_path=eq.${encodeURIComponent(path)}`, { method: "DELETE" });
}
export async function purgeFolder(bucket: string, prefix: string, deadline: number): Promise<boolean> {
  while (Date.now() < deadline) {
    const response = await storageAdmin(`/storage/v1/object/list/${bucket}`, { method: "POST", body: JSON.stringify({ prefix, limit: 50, offset: 0 }) }, true);
    if (response.status === 404) return true;
    const rows: { name: string; id?: string | null }[] = await response.json();
    if (!rows.length) return true;
    for (const row of rows) {
      if (Date.now() >= deadline) return false;
      if (!/^[a-zA-Z0-9._-]+$/.test(row.name)) throw configuration("Se encontró un archivo que requiere limpieza administrativa");
      const path = `${prefix}/${row.name}`;
      if (row.id) await removeFile(bucket, path);
      else if (!await purgeFolder(bucket, path, deadline)) return false;
    }
  }
  return false;
}
