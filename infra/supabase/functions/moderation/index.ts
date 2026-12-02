import { endpoint } from "../_shared/http.ts";
import { HttpError, identifier } from "../_shared/errors.ts";
import { beginTransaction, commit, getDocument, patchWrite, queryDocuments, updateWrite } from "../_shared/firestore.ts";

const queues: Record<string, [string, string, string]> = {
  reports: ["reports", "status", "open"], disputes: ["referenceDisputes", "status", "open"],
  conversations: ["conversationReports", "status", "open"], companies: ["companyVerificationRequests", "status", "pending"],
  firstoffers: ["opportunities", "status", "review"],
};
Deno.serve(endpoint(async (session, body) => {
  // This registry is administered out of band; clients cannot grant themselves access.
  const moderator = await getDocument(`moderators/${session.uid}`);
  if (moderator?.data.enabled !== true) throw new HttpError(403, "moderator_required", "Solo el equipo autorizado puede revisar casos");
  const type = String(body.queue); const spec = queues[type];
  if (!spec) throw new HttpError(400, "invalid_queue", "Cola no válida");
  const [collection, field, pending] = spec;
  if (body.operation === "list") {
    const rows = await queryDocuments(collection, field, pending, 50);
    const items = [];
    for (const row of rows) {
      const item = { id: row.path.split('/').pop(), ...row.data } as Record<string, unknown>;
      if (type === "reports" && row.data.opportunityId) item.context = (await getDocument(`opportunities/${identifier(row.data.opportunityId)}`))?.data;
      if (type === "disputes") item.context = (await getDocument(`workReferences/${identifier(item.id)}`))?.data;
      items.push(item);
    }
    return { items };
  }
  if (body.operation !== "resolve") throw new HttpError(400, "invalid_operation", "Operación no válida");
  const id = identifier(body.id); const action = String(body.action);
  const allowed = type === "reports" ? ["keep", "remove"] : type === "disputes" ? ["keep", "hide"] : type === "conversations" ? ["review"] : ["approve", "reject"];
  if (!allowed.includes(action)) throw new HttpError(400, "invalid_action", "Decisión no válida");
  const tx = await beginTransaction();
  const path = `${collection}/${id}`; const row = await getDocument(path, tx);
  if (!row || row.data.status !== pending) throw new HttpError(409, "already_resolved", "El caso ya fue atendido. Actualiza la cola");
  const now = new Date(); const writes: unknown[] = [];
  let resolution = action;
  if (type === "companies") {
    const owner = await getDocument(`users/${id}`, tx); const deletion = await getDocument(`deletionJobs/${id}`, tx);
    if (!owner || deletion || owner.data.accountType !== "company" || owner.data.organization !== row.data.organization) throw new HttpError(409, "company_changed", "La empresa cambió; solicita una revisión nueva");
    resolution = action === "approve" ? "approved" : "rejected";
    writes.push(updateWrite(`companyVerifications/${id}`, { status: resolution, organization: row.data.organization, reviewedAt: now }));
    writes.push(patchWrite(path, { status: resolution, reviewedAt: now }));
  } else if (type === "firstoffers") {
    const ownerId = identifier(row.data.ownerId);
    const owner = await getDocument(`users/${ownerId}`, tx); const deletion = await getDocument(`deletionJobs/${ownerId}`, tx);
    if (!owner || deletion) throw new HttpError(409, "account_unavailable", "La cuenta ya no está disponible");
    if (action === "approve" && Date.parse(String(row.data.applicationDeadline)) <= now.getTime()) throw new HttpError(409, "expired", "La fecha venció; solicita actualizar la oferta");
    writes.push(patchWrite(path, { status: action === "approve" ? "published" : "removed", updatedAt: now, ...(action === "reject" ? { removedAt: now } : {}) }));
    if (action === "approve") writes.push(updateWrite(`publisherTrust/${ownerId}`, { approved: true, firstApprovedOpportunityId: id, approvedAt: now }));
  } else {
    if (type === "reports" && action === "remove") {
      const jobPath = `opportunities/${identifier(row.data.opportunityId)}`; const job = await getDocument(jobPath, tx);
      if (job?.data.status === "published") writes.push(patchWrite(jobPath, { status: "removed", removedAt: now }));
    }
    if (type === "disputes" && action === "hide") {
      const referencePath = `workReferences/${id}`; const reference = await getDocument(referencePath, tx);
      if (reference) writes.push(patchWrite(referencePath, { visible: false, moderationHidden: true }));
    }
    resolution = type === "conversations" ? "reviewed" : action === "remove" ? "removed" : action === "keep" ? "kept" : action;
    writes.push(patchWrite(path, { status: "resolved", resolution, resolvedAt: now }));
  }
  writes.push(updateWrite(`moderationActions/${crypto.randomUUID()}`, {
    type: type === "conversations" ? "conversation" : type === "disputes" ? "reference" : type,
    reportId: id, ...(type === "disputes" ? { referenceId: id } : {}),
    ...(type === "companies" ? { ownerId: id } : type === "firstoffers" ? { ownerId: row.data.ownerId } : {}),
    ...(row.data.opportunityId ? { opportunityId: row.data.opportunityId } : type === "firstoffers" ? { opportunityId: id } : {}),
    action: resolution, operatorId: session.uid, operator: String(moderator.data.name ?? "Equipo TuEmpuje").slice(0,100), createdAt: now,
  }, { exists: false }));
  await commit(writes, tx);
  return { resolved: true, resolution };
}));
