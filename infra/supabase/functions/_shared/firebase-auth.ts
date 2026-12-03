import { importX509, jwtVerify } from "npm:jose@6.2.19";
import { configuration, HttpError, identifier } from "./errors.ts";
import { googleRequest, projectId } from "./google.ts";
import { getDocument } from "./firestore.ts";

const certificatesUrl = "https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com";
let certificates: Record<string, string> = {}; let until = 0; let refreshedAt = 0; let refresh: Promise<void> | undefined;
async function signingKey(kid: string) {
  if (Date.now() >= until || (!certificates[kid] && Date.now() - refreshedAt > 60_000)) {
    refresh ??= (async () => {
      const response = await fetch(certificatesUrl, { signal: AbortSignal.timeout(10_000) });
      if (!response.ok) throw configuration("No se pudo verificar la sesión");
      certificates = await response.json();
      refreshedAt = Date.now();
      const seconds = Number(response.headers.get("cache-control")?.match(/max-age=(\d+)/)?.[1] ?? 300);
      until = Date.now() + Math.min(Math.max(seconds, 60), 86400) * 1000;
    })().finally(() => { refresh = undefined; });
    await refresh;
  }
  const certificate = certificates[kid];
  if (!certificate) throw new HttpError(401, "invalid_session", "Vuelve a iniciar sesión");
  return importX509(certificate, "RS256");
}
export type Session = { uid: string; authTime: number; verifiedEmail: boolean };
export async function requireSession(request: Request, options: { verified?: boolean; recent?: boolean; allowDeleting?: boolean; allowDeleted?: boolean } = {}): Promise<Session> {
  const token = request.headers.get("authorization")?.match(/^Bearer ([^\s]+)$/i)?.[1];
  if (!token || token.length > 12_000) throw new HttpError(401, "authentication_required", "Inicia sesión con tu cuenta");
  const project = projectId();
  let payload;
  try {
    ({ payload } = await jwtVerify(token, async header => {
      if (!header.kid || header.alg !== "RS256") throw new Error();
      return signingKey(header.kid);
    }, { algorithms: ["RS256"], issuer: `https://securetoken.google.com/${project}`, audience: project, clockTolerance: 5,
      requiredClaims: ["exp", "iat", "sub", "auth_time"] }));
  } catch (error) { if (error instanceof HttpError && error.status === 503) throw error; throw new HttpError(401, "invalid_session", "La sesión no es válida o venció"); }
  const uid = identifier(payload.sub);
  const now = Math.floor(Date.now() / 1000); const authTime = Number(payload.auth_time);
  const firebase = payload.firebase as { sign_in_provider?: string; tenant?: string } | undefined;
  if (uid.length > 128 || typeof payload.auth_time !== "number" || !Number.isFinite(authTime) || authTime <= 0 || authTime > now + 5 || Number(payload.iat) > now + 5 || firebase?.sign_in_provider === "anonymous" || firebase?.tenant) throw new HttpError(401, "account_required", "Inicia sesión con tu cuenta");
  const response = await googleRequest(`https://identitytoolkit.googleapis.com/v1/projects/${project}/accounts:lookup`, { method: "POST", body: JSON.stringify({ localId: [uid] }) });
  if (!response.ok) throw configuration("No se pudo comprobar la cuenta");
  const user = (await response.json()).users?.[0];
  if (!user && options.allowDeleted) {
    const deletion = await getDocument(`deletionJobs/${uid}`);
    if (deletion && Number(deletion.data.stage) >= 5) return { uid, authTime, verifiedEmail: false };
  }
  if (!user || user.localId !== uid || user.disabled || authTime < Number(user.validSince ?? 0)) throw new HttpError(401, "revoked_session", "Vuelve a iniciar sesión");
  if (options.verified !== false && user.emailVerified !== true) throw new HttpError(403, "email_unverified", "Verifica tu correo para continuar");
  if (options.recent && now - authTime > 300) throw new HttpError(401, "recent_login_required", "Vuelve a iniciar sesión antes de esta operación");
  if (!options.allowDeleting && await getDocument(`deletionJobs/${uid}`)) throw new HttpError(409, "account_deleting", "La cuenta se está eliminando");
  return { uid, authTime, verifiedEmail: user.emailVerified === true };
}
