const { FieldValue } = require('firebase-admin/firestore');

async function listCompanyRequests(db) {
  const snapshot = await db.collection('companyVerificationRequests').where('status', '==', 'pending').limit(50).get();
  return snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }));
}

async function resolveCompanyRequest(db, uid, action, operator) {
  if (!uid || uid.includes('/') || !['approve', 'reject'].includes(action) || !operator?.trim()) throw new Error('Revisión no válida');
  const request = db.collection('companyVerificationRequests').doc(uid);
  const publicIdentity = db.collection('companyVerifications').doc(uid);
  const profile = db.collection('users').doc(uid);
  const audit = db.collection('moderationActions').doc();
  return db.runTransaction(async tx => {
    const [pending, owner] = await Promise.all([tx.get(request), tx.get(profile)]);
    if (!pending.exists || pending.get('status') !== 'pending') throw new Error('La solicitud ya fue atendida');
    if (!owner.exists || owner.get('accountType') !== 'company' || owner.get('organization') !== pending.get('organization')) throw new Error('La empresa cambió. Solicita una nueva revisión');
    const status = action === 'approve' ? 'approved' : 'rejected';
    tx.update(request, { status, reviewedAt: FieldValue.serverTimestamp() });
    tx.set(publicIdentity, { status, organization: pending.get('organization'), reviewedAt: FieldValue.serverTimestamp() });
    tx.create(audit, { type: 'companyVerification', ownerId: uid, action, operator: operator.trim().slice(0, 100), createdAt: FieldValue.serverTimestamp() });
    return status;
  });
}
module.exports = { listCompanyRequests, resolveCompanyRequest };
