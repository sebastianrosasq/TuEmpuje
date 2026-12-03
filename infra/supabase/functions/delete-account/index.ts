import { endpoint } from "../_shared/http.ts";
import { HttpError } from "../_shared/errors.ts";
import { beginTransaction, commit, getDocument, listDocuments, childCollections, queryDocuments, documentName, patchWrite, updateWrite, type Row } from "../_shared/firestore.ts";
import { googleRequest, projectId } from "../_shared/google.ts";
import { lockStorage, purgeFolder, removeFile, storageAdmin } from "../_shared/private-storage.ts";

class TimeBudget extends Error {}
async function deleteTree(path: string, deadline: number): Promise<void> {
  if (Date.now() >= deadline) throw new TimeBudget();
  if (path.endsWith("/privateFiles/cv")) {
    const file = await getDocument(path);
    if (file?.data.provider === "supabase" && typeof file.data.storagePath === "string") await removeFile("application-cvs", file.data.storagePath);
  }
  for (const collection of await childCollections(path)) {
    while (true) {
      if (Date.now() >= deadline) throw new TimeBudget();
      const page = await listDocuments(`${path}/${collection}`, 25);
      if (!page.rows.length) break;
      for (const row of page.rows) await deleteTree(row.path, deadline);
    }
  }
  if (Date.now() >= deadline) throw new TimeBudget();
  await commit([{ delete: documentName(path) }]);
}
async function deleteRelated(row: Row, deadline: number) {
  const id = row.path.split("/").pop()!;
  if (row.path.startsWith("opportunities/")) {
    while (true) { const reviews = await queryDocuments("reviews", "opportunityId", id, 25, true); if (!reviews.length) break; for (const review of reviews) await deleteTree(review.path, deadline); }
    for (const [collection, field] of [["reports", "opportunityId"], ["conversationReports", "opportunityId"], ["workReferences", "opportunityId"], ["moderationActions", "opportunityId"]]) {
      while (true) { const page = await queryDocuments(collection, field, id); if (!page.length) break; for (const item of page) await deleteRelated(item, deadline); }
    }
  }
  if (row.path.startsWith("workReferences/")) {
    while (true) {
      const actions = await queryDocuments("moderationActions", "referenceId", id);
      if (!actions.length) break;
      for (const action of actions) await deleteTree(action.path, deadline);
    }
    await deleteTree(`referenceDisputes/${id}`, deadline);
  }
  if (/^(reports|conversationReports)\//.test(row.path)) {
    const actions = await queryDocuments("moderationActions", "reportId", id);
    for (const action of actions) {
      if ((row.path.startsWith("conversationReports/") && action.data.type === "conversation") ||
          (row.path.startsWith("reports/") && action.data.type !== "conversation" && !action.data.referenceId)) await deleteTree(action.path, deadline);
    }
  }
  await deleteTree(row.path, deadline);
}

Deno.serve(endpoint(async (session, body) => {
  if (body.confirm !== "ELIMINAR") throw new HttpError(400, "confirmation_required", "Confirma la eliminación de tu cuenta");
  const markerPath = `deletionJobs/${session.uid}`;
  let marker = await getDocument(markerPath);
  if (marker?.data.completedAt) return { completed: true };
  if (!marker && Math.floor(Date.now() / 1000) - session.authTime > 300) throw new HttpError(401, "recent_login_required", "Verifica tu identidad nuevamente antes de eliminar la cuenta");
  // Fails closed before deleting data if the storage revocation migration is missing.
  await lockStorage(session.uid);
  const transaction = await beginTransaction(); marker = await getDocument(markerPath, transaction);
  if (Date.parse(String(marker?.data.leaseUntil)) > Date.now()) throw new HttpError(409, "deletion_processing", "La eliminación ya está en curso");
  await commit([updateWrite(markerPath, { ...(marker?.data ?? {}), ownerId: session.uid, startedAt: marker?.data.startedAt ? new Date(String(marker.data.startedAt)) : new Date(),
    stage: Number(marker?.data.stage ?? 0), leaseUntil: new Date(Date.now() + 65_000) })], transaction);
  const deadline = Date.now() + 22_000;
  let stage = Number(marker?.data.stage ?? 0);
  try {
    if (stage === 0) {
      await storageAdmin(`/rest/v1/cv_shares?or=(owner_uid.eq.${encodeURIComponent(session.uid)},recipient_uid.eq.${encodeURIComponent(session.uid)})`, { method: "DELETE" });
      for (const bucket of ["application-cvs", "profile-photos", "career-certificates"]) if (!await purgeFolder(bucket, session.uid, deadline)) throw new TimeBudget();
      stage = 1; await commit([patchWrite(markerPath, { stage })]);
    }
    if (stage === 1) {
      while (true) {
        const owned = await queryDocuments("opportunities", "ownerId", session.uid, 5);
        if (!owned.length) break;
        for (const row of owned) await deleteRelated(row, deadline);
      }
      stage = 2; await commit([patchWrite(markerPath, { stage })]);
    }
    if (stage === 2) {
      while (true) {
        const applications = await queryDocuments("applications", "applicantId", session.uid, 5, true);
        if (!applications.length) break;
        for (const app of applications) {
          // Preserve parent until its children are removed, then adjust vacancy atomically.
          for (const child of await childCollections(app.path)) {
            while (true) { const rows = await listDocuments(`${app.path}/${child}`, 10); if (!rows.rows.length) break; for (const row of rows.rows) await deleteTree(row.path, deadline); }
          }
          if (Date.now() >= deadline) throw new TimeBudget();
          const tx = await beginTransaction(); const fresh = await getDocument(app.path, tx); const jobPath = app.path.split("/applications/")[0]; const job = await getDocument(jobPath, tx);
          const writes: unknown[] = [{ delete: documentName(app.path) }];
          if (fresh?.data.status === "selected" && job) writes.push(patchWrite(jobPath, { selectedCount: Math.max(0, Number(job.data.selectedCount ?? 0) - 1) }));
          await commit(writes, tx);
        }
      }
      stage = 3; await commit([patchWrite(markerPath, { stage })]);
    }
    if (stage === 3) {
      while (true) { const followers = await queryDocuments("following", "companyId", session.uid, 25, true); if (!followers.length) break; for (const row of followers) await deleteTree(row.path, deadline); }
      while (true) { const reviews = await queryDocuments("reviews", "authorId", session.uid, 25, true); if (!reviews.length) break; for (const review of reviews) await deleteTree(review.path, deadline); }
      await deleteTree(`companies/${session.uid}`, deadline);
      for (const [collection, field] of [["workReferences", "workerId"], ["workReferences", "authorId"], ["reports", "reporterId"], ["conversationReports", "reporterId"], ["conversationReports", "applicantId"], ["assistantRequests", "ownerId"], ["notificationEvents", "senderId"], ["notificationEvents", "recipientId"], ["serverQuotas", "ownerId"], ["moderationActions", "ownerId"], ["moderationActions", "operatorId"]]) {
        while (true) { const rows = await queryDocuments(collection, field, session.uid); if (!rows.length) break; for (const row of rows) await deleteRelated(row, deadline); }
      }
      for (const collection of ["companyVerificationRequests", "companyVerifications", "publisherTrust", "deletionRequests", "moderators"]) await deleteTree(`${collection}/${session.uid}`, deadline);
      stage = 4; await commit([patchWrite(markerPath, { stage })]);
    }
    if (stage === 4) { await deleteTree(`users/${session.uid}`, deadline); stage = 5; await commit([patchWrite(markerPath, { stage })]); }
    const response = await googleRequest(`https://identitytoolkit.googleapis.com/v1/projects/${projectId()}/accounts:delete`, { method: "POST", body: JSON.stringify({ localId: session.uid }) });
    if (!response.ok) {
      const failure = await response.json().catch(() => ({}));
      if (failure.error?.message !== "USER_NOT_FOUND") throw new HttpError(503, "identity_delete_unconfirmed", "Los datos se limpiaron, pero falta confirmar la eliminación de la identidad. Reintenta");
    }
    await commit([patchWrite(markerPath, { stage: 6, completedAt: new Date(), leaseUntil: new Date(0), expireAt: new Date(Date.now() + 2 * 3600000) })]);
    return { completed: true };
  } catch (error) {
    await commit([patchWrite(markerPath, { leaseUntil: new Date(0), stage })]).catch(() => {});
    if (error instanceof TimeBudget) return { completed: false, next: true, stage };
    throw error;
  }
}, { verified: false, allowDeleting: true, allowDeleted: true }));
