const { FieldValue } = require('firebase-admin/firestore');
async function listFirstOffers(db) {
  const snapshot = await db.collection('opportunities').where('status', '==', 'review').limit(50).get();
  return snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }));
}
async function resolveFirstOffer(db, id, action, operator) {
  if (!id || id.includes('/') || !['approve', 'reject'].includes(action) || !operator?.trim()) throw new Error('Decisión no válida');
  const ref = db.collection('opportunities').doc(id);
  const audit = db.collection('moderationActions').doc();
  return db.runTransaction(async tx => {
    const offer = await tx.get(ref);
    if (!offer.exists || offer.get('status') !== 'review') throw new Error('La oferta ya no está pendiente');
    const uid = offer.get('ownerId');
    const [profile, deletion] = await Promise.all([tx.get(db.collection('users').doc(uid)), tx.get(db.collection('deletionJobs').doc(uid))]);
    if (!profile.exists || deletion.exists) throw new Error('La cuenta no está activa');
    if (action === 'approve' && offer.get('applicationDeadline')?.toMillis() <= Date.now()) throw new Error('El plazo venció; solicita una actualización');
    const status = action === 'approve' ? 'published' : 'removed';
    tx.update(ref, { status, updatedAt: FieldValue.serverTimestamp(), ...(action === 'reject' ? { removedAt: FieldValue.serverTimestamp() } : {}) });
    if (action === 'approve') tx.set(db.collection('publisherTrust').doc(uid), { approved: true, firstApprovedOpportunityId: id, approvedAt: FieldValue.serverTimestamp() });
    tx.create(audit, { type: 'firstOffer', opportunityId: id, ownerId: uid, action, operator: operator.trim().slice(0, 100), createdAt: FieldValue.serverTimestamp() });
    return status;
  });
}
module.exports = { listFirstOffers, resolveFirstOffer };
