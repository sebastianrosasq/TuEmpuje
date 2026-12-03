const { onCall, onRequest, HttpsError } = require("firebase-functions/v2/https");
const cors = require("cors")({ origin: false });
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { createDeletionService } = require("./account-deletion.cjs");
const { createOpportunitiesService } = require("./opportunities-api.cjs");

initializeApp();
const deleteAccountData = createDeletionService(getFirestore());
const opportunitiesApi = createOpportunitiesService(getFirestore());

exports.opportunitiesRest = onRequest({ region: "us-central1" }, (request, response) => cors(request, response, async () => {
  try {
    const token = String(request.headers.authorization || "").replace(/^Bearer\s+/, "");
    if (!token) return response.status(401).json({ error: "Inicia sesión para continuar" });
    const identity = await require("firebase-admin/auth").getAuth().verifyIdToken(token);
    const uid = identity.uid;
    if (request.method === "POST" && identity.email_verified !== true) return response.status(403).json({ error: "Verifica tu correo antes de publicar o postular" });
    // El prefijo de la función cambia entre emulador y Cloud Functions. Normalizamos
    // los segmentos para que Retrofit pueda usar la misma ruta en ambos entornos.
    const segments = request.path.split("/").filter(Boolean);
    const route = segments[0] === "opportunities" ? segments.slice(1) : segments;
    const id = route[0] || "";
    if (request.method === "GET" && route.length === 0) return response.json(await opportunitiesApi.list(uid));
    if (request.method === "POST" && route.length === 0) return response.status(201).json(await opportunitiesApi.create(uid, request.body));
    if (request.method === "POST" && route.length === 2 && route[1] === "applications") {
      await opportunitiesApi.apply(uid, id, request.body || {});
      return response.status(204).end();
    }
    if (request.method === "PATCH" && route.length === 1) return response.json(await opportunitiesApi.update(uid, id, request.body));
    if (request.method === "DELETE" && route.length === 1) { await opportunitiesApi.remove(uid, id); return response.status(204).end(); }
    return response.status(404).json({ error: "Ruta no encontrada" });
  } catch (error) { return response.status(400).json({ error: error.message || "No se pudo completar la operación" }); }
}));

exports.deleteAccount = onCall({ region: "us-central1", timeoutSeconds: 540 }, async request => {
  const uid = request.auth?.uid;
  const authTime = request.auth?.token?.auth_time;
  if (!uid) throw new HttpsError("unauthenticated", "Inicia sesión para continuar");
  if (typeof authTime !== "number" || Math.floor(Date.now() / 1000) - authTime > 300 || authTime > Math.floor(Date.now() / 1000) + 60) {
    throw new HttpsError("failed-precondition", "Confirma tu identidad de nuevo para continuar");
  }
  await deleteAccountData(uid);
  return { deleted: true };
});
