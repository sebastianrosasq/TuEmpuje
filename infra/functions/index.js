const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { createDeletionService } = require("./account-deletion.cjs");

initializeApp();
const deleteAccountData = createDeletionService(getFirestore());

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
