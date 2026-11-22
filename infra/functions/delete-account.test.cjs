const test = require("node:test");
const assert = require("node:assert/strict");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, Timestamp } = require("firebase-admin/firestore");
const { listPending, processRequest, cleanupCompleted } = require("./deletion-requests.cjs");
const { createDeletionService } = require("./account-deletion.cjs");

initializeApp({ projectId: "demo-tuempuje" });
const db = getFirestore();
const endpoint = "http://127.0.0.1:5001/demo-tuempuje/us-central1/deleteAccount";

async function call(token) {
  return fetch(endpoint, { method: "POST", headers: { "content-type": "application/json", ...(token ? { authorization: `Bearer ${token}` } : {}) }, body: JSON.stringify({ data: {} }) });
}

test("la eliminación requiere autenticación y elimina datos asociados sin afectar a terceros", async () => {
  assert.equal((await call()).status, 401);
  const signup = await fetch("http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo", {
    method: "POST", headers: { "content-type": "application/json" },
    body: JSON.stringify({ email: "persona@example.test", password: "Prueba1234", returnSecureToken: true }),
  });
  const account = await signup.json();
  assert.ok(account.idToken);
  const uid = account.localId;
  await db.collection("users").doc(uid).set({ uid });
  const own = db.collection("opportunities").doc("propia");
  const other = db.collection("opportunities").doc("ajena");
  await own.set({ ownerId: uid, selectedCount: 0 });
  await own.collection("applications").doc("otra-persona").set({ applicantId: "otra-persona" });
  await other.set({ ownerId: "otra-persona", selectedCount: 1 });
  await other.collection("applications").doc(uid).set({ applicantId: uid, status: "selected" });
  await other.collection("applications").doc(uid).collection("messages").doc("mensaje").set({ senderId: uid, text: "Hola" });
  await other.collection("applications").doc(uid).collection("privateFiles").doc("cv").set({ contentType: "application/pdf" });
  await other.collection("applications").doc(uid).collection("blocks").doc(uid).set({ createdAt: new Date() });
  await other.collection("applications").doc(uid).collection("extra").doc("archivo").collection("historial").doc("detalle").set({ dato: "privado" });
  await db.collection("users").doc(uid).collection("journal").doc("experiencia").set({ title: "Experiencia" });
  await db.collection("users").doc(uid).collection("otra-seccion").doc("detalle").set({ dato: "privado" });
  await db.collection("reports").doc("reporte-propio").set({ reporterId: uid, opportunityId: "ajena" });
  await db.collection("reports").doc("reporte-ajeno").set({ reporterId: "otra-persona", opportunityId: "propia" });
  await db.collection("conversationReports").doc("conversacion-propia").set({ reporterId: uid, opportunityId: "ajena", applicantId: uid });
  await db.collection("conversationReports").doc("conversacion-ajena").set({ reporterId: "otra-persona", opportunityId: "propia", applicantId: "otra-persona" });
  await db.collection("conversationReports").doc("conversacion-conservada").set({ reporterId: "tercero", opportunityId: "tercero", applicantId: "otro" });
  await db.collection("moderationActions").doc("accion-conversacion").set({ type: "conversation", reportId: "conversacion-propia", action: "reviewed" });
  await db.collection("moderationActions").doc("accion-ajena").set({ type: "opportunity", reportId: "conversacion-propia", action: "kept" });
  await db.collection("moderationActions").doc("accion-reporte").set({ reportId: "reporte-propio", opportunityId: "ajena", action: "kept" });
  await db.collection("moderationActions").doc("accion-referencia").set({ type: "reference", referenceId: `ajena_${uid}`, action: "kept" });
  await db.collection("workReferences").doc("propia_otra-persona").set({ opportunityId: "propia", workerId: "otra-persona", authorId: uid });
  await db.collection("referenceDisputes").doc("propia_otra-persona").set({ workerId: "otra-persona" });
  await db.collection("workReferences").doc(`ajena_${uid}`).set({ opportunityId: "ajena", workerId: uid, authorId: "otra-persona" });
  await db.collection("referenceDisputes").doc(`ajena_${uid}`).set({ workerId: uid });
  await db.collection("workReferences").doc("tercero_conservado").set({ opportunityId: "tercero", workerId: "otra-persona", authorId: "tercero" });
  const response = await call(account.idToken);
  assert.equal(response.status, 200, await response.text());
  assert.equal((await db.collection("users").doc(uid).get()).exists, false);
  assert.equal((await own.get()).exists, false);
  assert.equal((await own.collection("applications").doc("otra-persona").get()).exists, false);
  assert.equal((await other.get()).get("selectedCount"), 0);
  assert.equal((await other.collection("applications").doc(uid).get()).exists, false);
  assert.equal((await other.collection("applications").doc(uid).collection("messages").get()).empty, true);
  assert.equal((await other.collection("applications").doc(uid).collection("privateFiles").get()).empty, true);
  assert.equal((await other.collection("applications").doc(uid).collection("blocks").get()).empty, true);
  assert.equal((await other.collection("applications").doc(uid).collection("extra").doc("archivo").collection("historial").get()).empty, true);
  assert.equal((await db.collection("users").doc(uid).collection("journal").get()).empty, true);
  assert.equal((await db.collection("users").doc(uid).collection("otra-seccion").get()).empty, true);
  assert.equal((await db.collection("reports").get()).empty, true);
  assert.equal((await db.collection("conversationReports").get()).size, 1);
  assert.equal((await db.collection("conversationReports").doc("conversacion-conservada").get()).exists, true);
  assert.equal((await db.collection("moderationActions").doc("accion-conversacion").get()).exists, false);
  assert.equal((await db.collection("moderationActions").doc("accion-ajena").get()).exists, true);
  assert.equal((await db.collection("moderationActions").doc("accion-reporte").get()).exists, false);
  assert.equal((await db.collection("moderationActions").doc("accion-referencia").get()).exists, false);
  assert.equal((await db.collection("workReferences").get()).size, 1);
  assert.equal((await db.collection("referenceDisputes").get()).empty, true);
  assert.ok((await db.collection("deletionJobs").doc(uid).get()).get("expireAt"));
  await assert.rejects(getAuth().getUser(uid), { code: "auth/user-not-found" });
});

test("el operador procesa solo solicitudes reales y puede reintentar un bloqueo incompleto", async () => {
  const uid = 'solicitud-manual';
  await getAuth().createUser({ uid, email: 'solicitud@example.test', password: 'Prueba1234' });
  await db.collection('users').doc(uid).set({ uid });
  await assert.rejects(processRequest(db, uid), /No existe una solicitud/);
  assert.ok(await getAuth().getUser(uid));
  await db.collection('deletionRequests').doc(uid).set({ status: 'pending', requestedAt: Timestamp.now() });
  await db.collection('deletionJobs').doc(uid).set({ startedAt: Timestamp.now() });
  assert.ok((await listPending(db)).some(request => request.uid === uid));
  await processRequest(db, uid);
  assert.equal((await db.collection('deletionRequests').doc(uid).get()).exists, false);
  assert.equal((await db.collection('users').doc(uid).get()).exists, false);
  await assert.rejects(getAuth().getUser(uid), { code: 'auth/user-not-found' });
  await assert.rejects(processRequest(db, uid), /No existe una solicitud/);
});

test("si falla la limpieza de una publicación, se conserva para reintentarla", async () => {
  const uid = 'reintento-limpieza';
  await getAuth().createUser({ uid, email: 'reintento@example.test', password: 'Prueba1234' });
  const job = db.collection('opportunities').doc('oferta-reintento');
  await job.set({ ownerId: uid });
  await job.collection('applications').doc('postulante').set({ applicantId: 'postulante' });
  const original = db.recursiveDelete.bind(db);
  db.recursiveDelete = async ref => {
    if (ref.path === 'opportunities/oferta-reintento/applications') throw new Error('Fallo simulado');
    return original(ref);
  };
  try { await assert.rejects(createDeletionService(db)(uid), /Fallo simulado/); }
  finally { db.recursiveDelete = original; }
  assert.equal((await job.get()).exists, true);
  assert.ok(await getAuth().getUser(uid));
  await createDeletionService(db)(uid);
  assert.equal((await job.get()).exists, false);
  await assert.rejects(getAuth().getUser(uid), { code: 'auth/user-not-found' });
});

test("la limpieza solo retira bloqueos vencidos de cuentas eliminadas", async () => {
  const expired = Timestamp.fromMillis(Date.now() - 1000);
  await getAuth().createUser({ uid: 'cuenta-activa', email: 'activa@example.test', password: 'Prueba1234' });
  await db.collection('deletionJobs').doc('cuenta-activa').set({ completedAt: expired, expireAt: expired });
  await db.collection('deletionJobs').doc('cuenta-borrada').set({ completedAt: expired, expireAt: expired });
  await db.collection('deletionJobs').doc('operacion-incompleta').set({ expireAt: expired });
  assert.equal(await cleanupCompleted(db, getAuth()), 1);
  assert.equal((await db.collection('deletionJobs').doc('cuenta-activa').get()).exists, true);
  assert.equal((await db.collection('deletionJobs').doc('operacion-incompleta').get()).exists, true);
});
