const { FieldValue, Timestamp } = require('firebase-admin/firestore');

function text(value, min, max) {
  return typeof value === 'string' && value.trim().length >= min && value.trim().length <= max;
}

function cleanOpportunity(input) {
  const value = {
    contractType: input?.contractType || '', jornada: input?.jornada || '', minimumEducation: input?.minimumEducation || '',
    experienceMonths: input?.experienceMonths == null ? null : Number(input.experienceMonths),
    title: input?.title?.trim(), description: input?.description?.trim(), location: input?.location?.trim(),
    pay: input?.pay?.trim(), duration: input?.duration?.trim(), requirements: input?.requirements?.trim(),
    category: input?.category?.trim(), vacancies: Number(input?.vacancies), workMode: input?.workMode,
    noExperienceRequired: input?.noExperienceRequired === true,
    includeBusiness: input?.includeBusiness === true,
    applicationDeadlineMillis: input?.applicationDeadlineMillis == null ? null : Number(input.applicationDeadlineMillis),
  };
  if (![['title', 3, 120], ['description', 10, 3000], ['location', 2, 120], ['pay', 3, 120], ['duration', 2, 120], ['requirements', 2, 1500], ['category', 2, 40]].every(([key, min, max]) => text(value[key], min, max)) || !Number.isInteger(value.vacancies) || value.vacancies < 1 || value.vacancies > 99 || !['Presencial', 'Híbrido', 'Remoto'].includes(value.workMode)) throw new Error('Los datos de la oportunidad no son válidos');
  if (!['', 'Por coordinar', 'Indeterminado', 'Plazo fijo', 'Prácticas preprofesionales', 'Prácticas profesionales', 'Servicios independientes', 'Trabajo por tarea'].includes(value.contractType)
    || !['', 'Por coordinar', 'Tiempo completo', 'Tiempo parcial', 'Por horas', 'Por tarea'].includes(value.jornada)
    || !['', 'Por coordinar', 'Sin requisito', 'Secundaria', 'Técnica en curso', 'Técnica completa', 'Universitaria en curso', 'Universitaria completa'].includes(value.minimumEducation)
    || (value.experienceMonths != null && (!Number.isInteger(value.experienceMonths) || value.experienceMonths < 0 || value.experienceMonths > 600))
    || (value.noExperienceRequired && value.experienceMonths != null && value.experienceMonths !== 0)) throw new Error('Revisa las condiciones estructuradas');
  if (value.applicationDeadlineMillis != null && (!Number.isFinite(value.applicationDeadlineMillis) || value.applicationDeadlineMillis < Date.now() - 86_400_000)) throw new Error('La fecha límite no es válida');
  const criteria = input?.structuredRequirements ?? [];
  if (!Array.isArray(criteria) || criteria.length > 8 || new Set(criteria.map(r => r?.id)).size !== criteria.length || criteria.some(r =>
    !/^[A-Za-z0-9_-]{1,160}$/.test(r?.id || '') || r.confirmedByPublisher !== true || !text(r.text, 2, 500) ||
    !['MUST', 'NICE'].includes(r.kind) || !['SKILL', 'EXPERIENCE', 'EDUCATION', 'AVAILABILITY', 'LOCATION', 'DOCUMENT'].includes(r.category) ||
    typeof r.evidenceExpected !== 'string' || r.evidenceExpected.length > 500 || typeof r.sourceQuote !== 'string' || r.sourceQuote.length > 1000 ||
    (value.noExperienceRequired && r.kind === 'MUST' && r.category === 'EXPERIENCE'))) throw new Error('Confirma los requisitos de la oportunidad');
  value.structuredRequirements = criteria.map(({ id, text, kind, category, evidenceExpected, sourceQuote }) => ({ id, text, kind, category, evidenceExpected, sourceQuote, confirmedByPublisher: true }));
  return value;
}

function serialize(doc) {
  const data = doc.data();
  return {
    id: doc.id, ...data,
    createdAt: data.createdAt?.toDate?.().toISOString() || null,
    updatedAt: data.updatedAt?.toDate?.().toISOString() || null,
    applicationDeadline: data.applicationDeadline?.toDate?.().toISOString() || null,
  };
}

function createOpportunitiesService(db) {
  async function profile(uid) {
    const snapshot = await db.collection('users').doc(uid).get();
    if (!snapshot.exists) throw new Error('Completa tu perfil antes de continuar');
    return snapshot.data();
  }
  return {
    async list(uid) {
      const [published, owned] = await Promise.all([
        db.collection('opportunities').where('status', '==', 'published').get(),
        db.collection('opportunities').where('ownerId', '==', uid).get(),
      ]);
      const rows = new Map();
      [...published.docs, ...owned.docs].forEach(doc => rows.set(doc.id, serialize(doc)));
      return [...rows.values()].sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''));
    },
    async create(uid, input) {
      const user = await profile(uid);
      if (!['person', 'company'].includes(user.accountType)) throw new Error('La cuenta no puede publicar oportunidades');
      const value = cleanOpportunity(input);
      const extra = user.accountType === 'company' && value.includeBusiness ? {
        publicBusinessName: user.organization || '', publicBusinessSector: user.businessSector || '', publicBusinessDescription: user.businessDescription || '',
      } : {};
      if (user.accountType === 'company' && !text(extra.publicBusinessName, 2, 100)) throw new Error('Completa el perfil de empresa antes de publicar');
      const trust = await db.collection('publisherTrust').doc(uid).get();
      const ref = db.collection('opportunities').doc();
      const { applicationDeadlineMillis, includeBusiness, structuredRequirements, ...fields } = value;
      const batch = db.batch();
      batch.set(ref, {
        ...fields, ...extra, ownerId: uid, ownerName: user.displayName, selectedCount: 0, status: trust.get('approved') === true ? 'published' : 'review',
        // La ruta REST conserva exactamente la misma semántica que la escritura
        // directa de Android. Una publicación propia nunca se vuelve externa por
        // pasar por el servidor.
        sourceType: 'direct', sourceLabel: 'TuEmpuje', applyMode: 'internal',
        createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp(),
        applicationDeadline: Timestamp.fromMillis(applicationDeadlineMillis ?? Date.now() + 30 * 86_400_000),
      });
      for (const { id, ...item } of structuredRequirements) batch.set(ref.collection('requirements').doc(id), {
        ...item, schemaVersion: 1, createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp(),
      });
      await batch.commit();
      return serialize(await ref.get());
    },
    async update(uid, id, input) {
      const ref = db.collection('opportunities').doc(id);
      const existing = await ref.get();
      if (!existing.exists || existing.get('ownerId') !== uid || !['published', 'review'].includes(existing.get('status')) || existing.get('selectedCount') !== 0) throw new Error('No puedes editar esta oportunidad');
      const value = cleanOpportunity(input);
      const { applicationDeadlineMillis, includeBusiness, structuredRequirements, ...fields } = value;
      const user = await profile(uid);
      const business = includeBusiness && user.accountType === 'company' ? {
        publicBusinessName: user.organization || '', publicBusinessSector: user.businessSector || '', publicBusinessDescription: user.businessDescription || '',
      } : {
        publicBusinessName: FieldValue.delete(), publicBusinessSector: FieldValue.delete(), publicBusinessDescription: FieldValue.delete(),
      };
      const criteriaChanged = existing.get('description') !== fields.description || existing.get('requirements') !== fields.requirements || existing.get('noExperienceRequired') !== fields.noExperienceRequired;
      const previousCriteria = criteriaChanged ? await ref.collection('requirements').get() : null;
      await db.runTransaction(async tx => {
        const fresh = await tx.get(ref);
        if (!fresh.get('updatedAt')?.isEqual(existing.get('updatedAt'))) throw new Error('La oferta cambi�; recarga antes de guardar');
        previousCriteria?.docs.forEach(row => tx.delete(row.ref));
        tx.update(ref, { ...fields, ...business, updatedAt: FieldValue.serverTimestamp(), ...(applicationDeadlineMillis ? { applicationDeadline: Timestamp.fromMillis(applicationDeadlineMillis) } : {}) });
      });
      return serialize(await ref.get());
    },
    async remove(uid, id) {
      const ref = db.collection('opportunities').doc(id);
      const existing = await ref.get();
      if (!existing.exists || existing.get('ownerId') !== uid || !['published', 'closed', 'review'].includes(existing.get('status'))) throw new Error('No puedes retirar esta oportunidad');
      await ref.update({ status: 'removed', removedAt: FieldValue.serverTimestamp() });
    },
    async apply(uid, id) {
      const [user, opportunity] = await Promise.all([profile(uid), db.collection('opportunities').doc(id).get()]);
      if (user.accountType !== 'person' || !opportunity.exists || opportunity.get('ownerId') === uid || opportunity.get('status') !== 'published') throw new Error('No puedes postular a esta oportunidad');
      if (!text(user.skills || '', 2, 500) || !text(user.availability || '', 2, 200)) throw new Error('Completa tus habilidades y disponibilidad antes de postular');
      const application = opportunity.ref.collection('applications').doc(uid);
      await db.runTransaction(async tx => {
        const current = await tx.get(application);
        if (current.exists && !['withdrawn', 'cancelled'].includes(current.get('status'))) throw new Error('Ya postulaste a esta oportunidad');
        const fresh = await tx.get(opportunity.ref);
        if (fresh.get('selectedCount') >= fresh.get('vacancies')) throw new Error('Las vacantes ya están cubiertas');
        tx.set(application, { applicantId: uid, applicantName: user.displayName, applicantSkills: user.skills, applicantExperience: user.experience || '', applicantAvailability: user.availability, applicantDistrict: user.district || '', applicantEducation: user.education || '', applicantPortfolio: user.portfolio || '', status: 'pending', cvAttached: false, createdAt: FieldValue.serverTimestamp() });
      });
    },
  };
}

module.exports = { createOpportunitiesService };
