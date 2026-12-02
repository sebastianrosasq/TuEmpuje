import { endpoint } from "../_shared/http.ts";
import { HttpError, identifier, configuration } from "../_shared/errors.ts";
import { beginTransaction, commit, getDocument, listDocuments, updateWrite, patchWrite, documentName } from "../_shared/firestore.ts";
import { googleRequest, projectId } from "../_shared/google.ts";

Deno.serve(endpoint(async (session, body) => {
  const jobId = identifier(body.opportunityId); const applicantId = identifier(body.applicantId);
  const type = body.type;
  if (!["message", "application", "status"].includes(String(type))) throw new HttpError(400, "invalid_event", "Evento no válido");
  const job = await getDocument(`opportunities/${jobId}`); const path = `opportunities/${jobId}/applications/${applicantId}`;
  const app = await getDocument(path);
  if (!job || !app || ![applicantId, job.data.ownerId].includes(session.uid)) throw new HttpError(403, "not_participant", "No puedes enviar este aviso");
  const owner = String(job.data.ownerId); const recipient = session.uid === owner ? applicantId : owner;
  if (recipient === session.uid || await getDocument(`deletionJobs/${recipient}`)) return { ok: true, delivered: false };
  if (await getDocument(`${path}/blocks/${session.uid}`) || await getDocument(`${path}/blocks/${recipient}`)) return { ok: true, delivered: false };
  let eventSource: string; let time: string; let title: string; let destination: string;
  if (type === "message") {
    const messageId = identifier(body.messageId);
    const message = await getDocument(`${path}/messages/${messageId}`);
    if (!message || message.data.senderId !== session.uid || typeof message.data.createdAt !== "string") throw new HttpError(403, "unconfirmed_message", "El mensaje no está confirmado");
    eventSource = `message/${messageId}`; time = message.data.createdAt;
    if (Date.parse(time) < Date.parse(String(app.data.createdAt))) throw new HttpError(409, "old_application", "El mensaje corresponde a una postulación anterior"); title = "Tienes un nuevo mensaje"; destination = "mensajes";
    // First response is derived from an existing server-timestamped message, never the device clock.
    if (session.uid === owner && !app.data.firstEmployerReplyAt) {
      const tx = await beginTransaction(); const current = await getDocument(path, tx);
      if (current && !current.data.firstEmployerReplyAt) await commit([patchWrite(path, { firstEmployerReplyAt: new Date(time), firstEmployerReplyMessageId: messageId })], tx);
    }
  } else if (type === "application") {
    if (session.uid !== applicantId || app.data.status !== "pending" || typeof app.data.createdAt !== "string") throw new HttpError(403, "unconfirmed_application", "La postulación no está confirmada");
    eventSource = "application"; time = app.data.createdAt; title = "Recibiste una postulación"; destination = "actividad";
  } else {
    const status = String(app.data.status);
    const allowed = session.uid === owner ? ["reviewing", "shortlisted", "interview", "selected", "rejected", "cancelled", "completed"] : ["withdrawn", "completed"];
    if (!allowed.includes(status) || (session.uid === applicantId && status === "completed" && !app.data.workerConfirmedAt)) throw new HttpError(403, "unconfirmed_change", "No puedes notificar este cambio");
    const timestamp = session.uid === applicantId && status === "completed" ? "workerConfirmedAt" : ({ reviewing: "reviewedAt", shortlisted: "shortlistedAt", interview: "interviewAt", selected: "selectedAt", rejected: "decisionAt", cancelled: "decisionAt", completed: "completedAt", withdrawn: "withdrawnAt" } as Record<string,string>)[status];
    time = String(app.data[timestamp] ?? ""); eventSource = `status/${status}`; title = "Hay novedades en una postulación"; destination = "actividad";
  }
  const age = Date.now() - Date.parse(time);
  if (!Number.isFinite(age) || age < -60_000 || age > 7 * 86400000) throw new HttpError(409, "event_expired", "El evento ya no es reciente");
  const hash = Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(`${jobId}/${applicantId}/${eventSource}/${time}/${recipient}`))), b => b.toString(16).padStart(2, "0")).join("");
  const eventPath = `notificationEvents/${hash}`; const quotaPath = `serverQuotas/notify-${session.uid}-${new Date().toISOString().slice(0, 10)}`;
  const tx = await beginTransaction(); const event = await getDocument(eventPath, tx); const quota = await getDocument(quotaPath, tx);
  if (event?.data.status === "completed") return { ok: true, alreadyProcessed: true };
  if (event && Date.parse(String(event.data.leaseUntil)) > Date.now()) throw new HttpError(409, "event_processing", "El aviso se está procesando");
  if (Number(quota?.data.count ?? 0) >= 200) throw new HttpError(429, "daily_limit", "Límite diario de avisos alcanzado");
  const historyPath = `users/${recipient}/notifications/${hash}`;
  const history = await getDocument(historyPath, tx);
  const writes: unknown[] = [updateWrite(eventPath, { status: "processing", leaseUntil: new Date(Date.now() + 90_000), senderId: session.uid, recipientId: recipient, opportunityId: jobId, applicantId, expiresAt: new Date(Date.now() + 30 * 86400000) }),
    updateWrite(quotaPath, { ownerId: session.uid, count: Number(quota?.data.count ?? 0) + 1, expiresAt: new Date(Date.now() + 8 * 86400000) })];
  if (!history) writes.push(updateWrite(historyPath, { schemaVersion: 1, type, title, body: "Abre TuEmpuje para consultar los detalles", destination, opportunityId: jobId, applicantId, read: false, createdAt: new Date(time) }, { exists: false }));
  await commit(writes, tx);
  try {
    const devices = await listDocuments(`users/${recipient}/devices`, 20);
    let delivered = 0;
    for (const device of devices.rows) {
      const data = device.data;
      const enabled = data.enabled === true && (type === "message" ? data.messages === true : data.statuses === true);
      if (!enabled || typeof data.token !== "string" || data.token.length < 20 || Date.parse(String(data.updatedAt)) < Date.now() - 45 * 86400000) continue;
      const response = await googleRequest(`https://fcm.googleapis.com/v1/projects/${projectId()}/messages:send`, { method: "POST", body: JSON.stringify({ message: {
        token: data.token, data: { eventId: hash, recipientId: recipient, type, title, body: "Abre TuEmpuje para consultar los detalles", destination },
        android: { priority: "high", ttl: "86400s" } } }) });
      if (response.ok) delivered++;
      else {
        const failure = await response.json().catch(() => ({}));
        if (failure.error?.details?.some((detail: { errorCode?: string }) => detail.errorCode === "UNREGISTERED")) await commit([{ delete: documentName(device.path) }]);
        else if (response.status === 429 || response.status >= 500 || response.status === 401 || response.status === 403) throw configuration("El servicio de avisos no pudo completar el envío");
      }
    }
    await commit([patchWrite(eventPath, { status: "completed", completedAt: new Date() })]);
    return { ok: true, delivered: delivered > 0 };
  } catch (error) {
    await commit([patchWrite(eventPath, { status: "retry", leaseUntil: new Date(0) })]).catch(() => {});
    throw error;
  }
}));
