import { importPKCS8, SignJWT } from "npm:jose@6.2.19";
import { configuration, required } from "./errors.ts";

type ServiceAccount = { project_id: string; client_email: string; private_key: string };
let account: ServiceAccount | undefined;
let cached: { value: string; until: number } | undefined;
let pending: Promise<string> | undefined;
export function projectId(): string {
  const id = required("FIREBASE_PROJECT_ID");
  if (!/^[a-z][a-z0-9-]{4,61}[a-z0-9]$/.test(id)) throw configuration();
  return id;
}
function serviceAccount(): ServiceAccount {
  if (account) return account;
  try {
    const parsed = JSON.parse(required("FIREBASE_SERVICE_ACCOUNT_JSON"));
    if (parsed.project_id !== projectId() || !parsed.client_email?.endsWith(".iam.gserviceaccount.com") || !parsed.private_key?.includes("BEGIN PRIVATE KEY")) throw new Error();
    account = parsed;
    return parsed;
  } catch { throw configuration(); }
}
export function googleAccessToken(): Promise<string> {
  if (cached && cached.until > Date.now()) return Promise.resolve(cached.value);
  if (pending) return pending;
  pending = (async () => {
    const account = serviceAccount();
    const key = await importPKCS8(account.private_key, "RS256");
    const assertion = await new SignJWT({ scope: "https://www.googleapis.com/auth/datastore https://www.googleapis.com/auth/identitytoolkit https://www.googleapis.com/auth/firebase.messaging" })
      .setProtectedHeader({ alg: "RS256" }).setIssuer(account.client_email).setAudience("https://oauth2.googleapis.com/token")
      .setIssuedAt().setExpirationTime("55m").sign(key);
    const response = await fetch("https://oauth2.googleapis.com/token", { method: "POST", signal: AbortSignal.timeout(15_000),
      headers: { "content-type": "application/x-www-form-urlencoded" }, body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion }) });
    if (!response.ok) throw configuration("No se pudo autenticar el servicio");
    const value = await response.json();
    if (typeof value.access_token !== "string" || !(value.expires_in > 120)) throw configuration();
    cached = { value: value.access_token, until: Date.now() + Math.min(Number(value.expires_in), 3600) * 1000 - 60_000 };
    return cached.value;
  })().finally(() => { pending = undefined; });
  return pending;
}
export async function googleRequest(url: string, init: RequestInit = {}): Promise<Response> {
  const target = new URL(url);
  if (target.protocol !== "https:" || target.username || target.password || !["firestore.googleapis.com", "identitytoolkit.googleapis.com", "fcm.googleapis.com"].includes(target.hostname)) throw configuration();
  const token = await googleAccessToken();
  return fetch(url, { ...init, signal: AbortSignal.timeout(15_000), headers: { ...Object.fromEntries(new Headers(init.headers)), authorization: `Bearer ${token}`, "content-type": "application/json" } });
}
