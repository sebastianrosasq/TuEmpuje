import { after, before, beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import {
  Bytes, Timestamp, collection, collectionGroup, deleteDoc, deleteField, doc, getDoc, getDocs, limit, query, runTransaction, serverTimestamp, setDoc, updateDoc, where, writeBatch,
} from 'firebase/firestore';

const projectId = 'demo-tuempuje';
let env;

const user = (uid) => env.authenticatedContext(uid, { email: `${uid}@example.invalid`, email_verified: true }).firestore();
const profile = (uid) => ({ uid, displayName: `Perfil ${uid}`, email: `${uid}@example.invalid`, dni: '12345678', phone: '987654321', skills: 'Edición', availability: 'Tardes', role: uid === 'cliente' ? 'employer' : 'worker', accountType: uid === 'cliente' ? 'company' : 'person', ...(uid === 'cliente' ? { organization: 'Empresa de prueba' } : {}) });
const opportunity = (uid) => ({
  ownerId: uid,
  ownerName: `Perfil ${uid}`,
  title: 'Ayudante de fotografía',
  description: 'Apoyo con equipo durante una sesión',
  location: 'Arequipa',
  pay: 'S/ 60 por jornada',
  duration: '4 horas',
  category: 'Ayudantía',
  requirements: 'Puntualidad',
  vacancies: 1,
  selectedCount: 0,
  status: 'published',
  createdAt: serverTimestamp(),
  updatedAt: serverTimestamp(),
  sourceType: 'direct',
  sourceLabel: 'TuEmpuje',
  applyMode: 'internal',
  ...(uid === 'cliente' ? { publicBusinessName: 'Empresa de prueba', publicBusinessSector: '', publicBusinessDescription: '' } : {}),
});
const application = (uid) => ({ applicantId: uid, applicantName: `Perfil ${uid}`, applicantSkills: 'Edición', applicantAvailability: 'Tardes', applicantExperience: '', applicantDistrict: '', applicantEducation: '', applicantPortfolio: '', status: 'pending', cvAttached: false, createdAt: serverTimestamp() });

before(async () => {
  env = await initializeTestEnvironment({
    projectId,
    firestore: { rules: await readFile(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    for (const uid of ['cliente', 'candidato', 'otro']) {
      await setDoc(doc(db, 'users', uid), profile(uid));
      await setDoc(doc(db, 'publisherTrust', uid), { approved: true });
    }
    await setDoc(doc(db, 'opportunities', 'oferta'), opportunity('cliente'));
  });
});

after(async () => {
  if (env) await env.cleanup();
});

test('la solicitud de eliminación requiere identidad reciente y solo es visible para su titular', async () => {
  const now = Math.floor(Date.now() / 1000);
  const owner = env.authenticatedContext('candidato', { email: 'candidato@example.invalid', auth_time: now }).firestore();
  const stale = env.authenticatedContext('otro', { email: 'otro@example.invalid', auth_time: now - 600 }).firestore();
  const request = doc(owner, 'deletionRequests', 'candidato');
  const pending = { status: 'pending', requestedAt: serverTimestamp() };
  await assertFails(setDoc(doc(stale, 'deletionRequests', 'otro'), pending));
  await assertFails(setDoc(doc(owner, 'deletionRequests', 'otro'), pending));
  await assertFails(setDoc(request, { ...pending, status: 'processed' }));
  await assertFails(setDoc(request, { ...pending, email: 'dato de más' }));
  await assertSucceeds(setDoc(request, pending));
  await assertSucceeds(getDoc(request));
  await assertFails(getDoc(doc(stale, 'deletionRequests', 'candidato')));
  await assertFails(getDocs(collection(owner, 'deletionRequests')));
  await assertFails(updateDoc(request, { status: 'processed' }));
  await assertFails(deleteDoc(request));
});

test('la fecha límite impide postulaciones posteriores y puede renovarse', async () => {
  const owner = user('cliente'); const candidate = user('candidato');
  const job = doc(owner, 'opportunities', 'con-fecha');
  const future = Timestamp.fromMillis(Date.now() + 86400000);
  const past = Timestamp.fromMillis(Date.now() - 86400000);
  await assertFails(setDoc(job, { ...opportunity('cliente'), applicationDeadline: past }));
  await assertSucceeds(setDoc(job, { ...opportunity('cliente'), applicationDeadline: future }));
  await env.withSecurityRulesDisabled(async context => updateDoc(doc(context.firestore(), 'opportunities', 'con-fecha'), { applicationDeadline: past }));
  await assertFails(setDoc(doc(candidate, 'opportunities', 'con-fecha', 'applications', 'candidato'), application('candidato')));
  await assertSucceeds(updateDoc(job, { applicationDeadline: future, updatedAt: serverTimestamp() }));
  await assertSucceeds(setDoc(doc(candidate, 'opportunities', 'con-fecha', 'applications', 'candidato'), application('candidato')));
});

test('la publicación directa conserva procedencia interna y el comprobante de CV es explícito', async () => {
  const owner = user('cliente'); const candidate = user('candidato');
  await assertFails(setDoc(doc(owner, 'opportunities', 'origen-alterado'), {
    ...opportunity('cliente'), sourceType: 'partner', sourceLabel: 'Fuente no autorizada', applyMode: 'external',
  }));
  const app = doc(candidate, 'opportunities', 'oferta', 'applications', 'candidato');
  const { cvAttached, ...legacyApplication } = application('candidato');
  await assertFails(setDoc(app, legacyApplication));
  await assertFails(setDoc(app, { ...application('candidato'), cvAttached: true }));
  const withFile = writeBatch(candidate);
  withFile.set(app, { ...application('candidato'), cvAttached: true });
  withFile.set(doc(candidate, 'opportunities', 'oferta', 'applications', 'candidato', 'privateFiles', 'cv'), { data: Bytes.fromUint8Array(new TextEncoder().encode('%PDF-adjunto')), contentType: 'application/pdf', updatedAt: serverTimestamp() });
  await assertSucceeds(withFile.commit());
});

test('la bitácora es privada y solo la persona titular modifica experiencias válidas', async () => {
  const candidate = user('candidato'); const other = user('otro'); const company = user('cliente');
  const path = ['users', 'candidato', 'journal', 'experiencia'];
  const data = { title: 'Apoyo en tienda', description: 'Organicé productos en una tienda familiar', skills: 'Organización', kind: 'Experiencia personal', createdAt: serverTimestamp(), updatedAt: serverTimestamp() };
  await assertSucceeds(setDoc(doc(candidate, ...path), data));
  await assertFails(getDoc(doc(other, ...path)));
  await assertFails(updateDoc(doc(other, ...path), { title: 'Cambiar', updatedAt: serverTimestamp() }));
  await assertFails(updateDoc(doc(candidate, ...path), { description: ' ', updatedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(candidate, ...path), { description: 'Atendí clientes y organicé productos', updatedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(candidate, ...path), { context: 'Tienda familiar', period: '2025', learning: 'Aprendí a organizar pedidos', updatedAt: serverTimestamp() }));
  await assertFails(updateDoc(doc(candidate, ...path), { learning: 'a'.repeat(501), updatedAt: serverTimestamp() }));
  await assertSucceeds(getDocs(query(collection(candidate, 'users', 'candidato', 'journal'), limit(50))));
  await assertFails(getDocs(collection(candidate, 'users', 'candidato', 'journal')));
  await assertFails(setDoc(doc(company, 'users', 'cliente', 'journal', 'experiencia'), data));
  await assertSucceeds(deleteDoc(doc(candidate, ...path)));
});

test('dos cuentas completan publicación, CV, mensajes y experiencia', async () => {
  const owner = user('cliente'); const candidate = user('candidato');
  const jobPath = ['opportunities', 'recorrido-integral'];
  const appPath = [...jobPath, 'applications', 'candidato'];
  await assertSucceeds(setDoc(doc(owner, ...jobPath), opportunity('cliente')));
  await assertSucceeds(getDoc(doc(candidate, ...jobPath)));
  const sendApplication = writeBatch(candidate);
  sendApplication.set(doc(candidate, ...appPath), application('candidato'));
  sendApplication.set(doc(candidate, ...appPath, 'privateFiles', 'cv'), { data: Bytes.fromUint8Array(new TextEncoder().encode('%PDF-ejemplo')), contentType: 'application/pdf', updatedAt: serverTimestamp() });
  await assertSucceeds(sendApplication.commit());
  await assertSucceeds(getDoc(doc(owner, ...appPath, 'privateFiles', 'cv')));
  await assertSucceeds(setDoc(doc(candidate, ...appPath, 'messages', 'saludo'), { senderId: 'candidato', text: 'Hola, puedo apoyar', createdAt: serverTimestamp() }));
  const selection = writeBatch(owner);
  selection.update(doc(owner, ...jobPath), { selectedCount: 1, lastSelectedApplicantId: 'candidato' });
  selection.update(doc(owner, ...appPath), { status: 'selected', selectedAt: serverTimestamp() });
  await assertSucceeds(selection.commit());
  await assertSucceeds(updateDoc(doc(owner, ...appPath), { status: 'completed', completedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(candidate, ...appPath), { workerConfirmedAt: serverTimestamp() }));
  assert.equal((await getDoc(doc(candidate, ...appPath))).data().status, 'completed');
});

test('un bloqueo impide enviar mensajes a ambos y solo quien bloqueó puede retirarlo', async () => {
  const candidate = user('candidato'); const owner = user('cliente'); const other = user('otro');
  await assertSucceeds(setDoc(doc(candidate, 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  const base = ['opportunities', 'oferta', 'applications', 'candidato'];
  const myBlock = doc(candidate, ...base, 'blocks', 'candidato');
  const message = db => setDoc(doc(db, ...base, 'messages', 'm-' + Math.random()), { senderId: db === candidate ? 'candidato' : 'cliente', text: 'Hola', createdAt: serverTimestamp() });
  await assertFails(setDoc(doc(other, ...base, 'blocks', 'candidato'), { createdAt: serverTimestamp() }));
  await assertSucceeds(setDoc(myBlock, { createdAt: serverTimestamp() }));
  await assertFails(message(candidate));
  await assertFails(message(owner));
  await assertFails(deleteDoc(doc(owner, ...base, 'blocks', 'candidato')));
  await assertSucceeds(deleteDoc(myBlock));
  await assertSucceeds(message(owner));
});

test('el CV de una postulación solo es visible para sus participantes y tiene tamaño limitado', async () => {
  const worker = user('candidato'); const owner = user('cliente'); const other = user('otro');
  const app = doc(worker, 'opportunities', 'oferta', 'applications', 'candidato');
  const cv = doc(worker, 'opportunities', 'oferta', 'applications', 'candidato', 'privateFiles', 'cv');
  const data = { data: Bytes.fromUint8Array(new TextEncoder().encode('%PDF-1.4\nexample')), contentType: 'application/pdf', updatedAt: serverTimestamp() };
  await assertFails(setDoc(cv, data));
  const batch = writeBatch(worker); batch.set(app, application('candidato')); batch.set(cv, data);
  await assertSucceeds(batch.commit());
  await assertSucceeds(getDoc(cv));
  await assertSucceeds(getDoc(doc(owner, 'opportunities', 'oferta', 'applications', 'candidato', 'privateFiles', 'cv')));
  await assertFails(getDoc(doc(other, 'opportunities', 'oferta', 'applications', 'candidato', 'privateFiles', 'cv')));
  await assertFails(getDocs(collection(owner, 'opportunities', 'oferta', 'applications', 'candidato', 'privateFiles')));
  await assertFails(setDoc(doc(other, 'opportunities', 'oferta', 'applications', 'candidato', 'privateFiles', 'cv'), data));
  await assertFails(setDoc(cv, { ...data, contentType: 'text/html' }));
  await assertFails(setDoc(cv, { ...data, data: Bytes.fromUint8Array(new Uint8Array(700001)) }));
  await assertFails(setDoc(doc(worker, 'opportunities', 'oferta', 'applications', 'candidato', 'privateFiles', 'otro'), data));
  await assertSucceeds(updateDoc(app, { status: 'withdrawn', withdrawnAt: serverTimestamp() }));
  await assertFails(getDoc(doc(owner, 'opportunities', 'oferta', 'applications', 'candidato', 'privateFiles', 'cv')));
  await assertSucceeds(deleteDoc(cv));
});

test('los metadatos del CV extendido no exponen datos ni admiten rutas ajenas', async () => {
  const worker = user('candidato'); const owner = user('cliente'); const other = user('otro');
  const job = doc(owner, 'opportunities', 'cv-privado');
  const app = doc(worker, 'opportunities', 'cv-privado', 'applications', 'candidato');
  const cv = doc(worker, 'opportunities', 'cv-privado', 'applications', 'candidato', 'privateFiles', 'cv');
  const path = 'candidato/123e4567-e89b-12d3-a456-426614174000.pdf';
  const metadata = { provider: 'supabase', storagePath: path, fileName: 'cv-postulante.pdf', size: 900000, contentType: 'application/pdf', status: 'available', updatedAt: serverTimestamp() };
  await assertSucceeds(setDoc(job, opportunity('cliente')));
  const batch = writeBatch(worker); batch.set(app, { ...application('candidato'), cvAttached: true }); batch.set(cv, metadata);
  await assertSucceeds(batch.commit());
  await assertSucceeds(getDoc(doc(owner, 'opportunities', 'cv-privado', 'applications', 'candidato', 'privateFiles', 'cv')));
  await assertFails(getDoc(doc(other, 'opportunities', 'cv-privado', 'applications', 'candidato', 'privateFiles', 'cv')));
  await assertFails(setDoc(doc(worker, 'opportunities', 'cv-privado', 'applications', 'candidato', 'privateFiles', 'cv'), { ...metadata, storagePath: 'otro/123e4567-e89b-12d3-a456-426614174000.pdf' }));
  await assertFails(setDoc(doc(worker, 'opportunities', 'cv-privado', 'applications', 'candidato', 'privateFiles', 'cv'), { ...metadata, size: 5000001 }));
});

test('solo el titular crea, lee y edita su perfil privado', async () => {
  const db = user('nueva');
  const own = doc(db, 'users', 'nueva');
  await assertSucceeds(setDoc(own, profile('nueva')));
  await assertSucceeds(getDoc(own));
  await assertSucceeds(updateDoc(own, { displayName: 'Nombre actualizado' }));
  await assertSucceeds(updateDoc(own, { skills: 'Edición', experience: 'Proyectos personales', availability: 'Tardes' }));
  await assertSucceeds(updateDoc(own, { nationality: 'Peruana' }));
  await assertSucceeds(updateDoc(own, { nationality: '' }));
  await assertFails(getDoc(doc(user('otro'), 'users', 'nueva')));
  await assertFails(getDocs(collection(user('otro'), 'users')));
  await assertFails(updateDoc(doc(user('otro'), 'users', 'nueva'), { displayName: 'Cambio ajeno' }));
  await assertFails(updateDoc(doc(user('otro'), 'users', 'nueva'), { skills: 'Cambio ajeno' }));
  await assertFails(updateDoc(own, { skills: 'x'.repeat(501) }));
});

test('impide suplantación de correo, identidad y privilegios en perfiles', async () => {
  const db = user('nueva');
  await assertFails(setDoc(doc(db, 'users', 'nueva'), { ...profile('nueva'), email: 'otro@example.invalid' }));
  await assertFails(setDoc(doc(db, 'users', 'otro'), profile('otro')));
  await assertFails(setDoc(doc(db, 'users', 'nueva'), { ...profile('nueva'), role: 'admin' }));
  await assertFails(setDoc(doc(db, 'users', 'nueva'), { ...profile('nueva'), displayName: 'A' }));
  await assertFails(setDoc(doc(db, 'users', 'nueva'), { ...profile('nueva'), displayName: '   ' }));
  await assertFails(setDoc(doc(db, 'users', 'nueva'), { ...profile('nueva'), dni: '123' }));
  await assertFails(setDoc(doc(db, 'users', 'nueva'), { ...profile('nueva'), phone: '123456789' }));
  const { phone, ...missingPhone } = profile('nueva');
  await assertFails(setDoc(doc(db, 'users', 'nueva'), missingPhone));
  await assertFails(updateDoc(doc(user('cliente'), 'users', 'cliente'), { email: 'otro@example.invalid' }));
  await assertFails(updateDoc(doc(user('cliente'), 'users', 'cliente'), { role: 'admin' }));
});

test('un invitado no puede leer ni escribir datos privados', async () => {
  const guest = env.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(guest, 'users', 'cliente')));
  await assertFails(getDoc(doc(guest, 'opportunities', 'oferta')));
  await assertFails(setDoc(doc(guest, 'users', 'invitado'), profile('invitado')));
  await assertFails(setDoc(doc(guest, 'opportunities', 'nueva'), opportunity('invitado')));
});

test('una persona publica y postula, una empresa publica sin poder postular', async () => {
  const person = user('candidato'); const company = user('cliente');
  await assertSucceeds(setDoc(doc(person, 'opportunities', 'solicitud-personal'), opportunity('candidato')));
  await assertSucceeds(setDoc(doc(person, 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  await assertFails(setDoc(doc(company, 'opportunities', 'solicitud-personal', 'applications', 'cliente'), application('cliente')));
  await assertFails(updateDoc(doc(user('otro'), 'users', 'cliente'), { accountType: 'person', role: 'worker' }));
  await assertFails(updateDoc(doc(person, 'users', 'candidato'), { businessType: 'NEGOCIO', organization: 'Empresa' }));
});

test('la cantidad de vacantes tiene el mismo límite que el formulario', async () => {
  const person = user('candidato');
  await assertSucceeds(setDoc(doc(person, 'opportunities', 'limite'), { ...opportunity('candidato'), vacancies: 99 }));
  await assertFails(setDoc(doc(person, 'opportunities', 'exceso'), { ...opportunity('candidato'), vacancies: 100 }));
});

test('una publicación no puede guardar campos obligatorios compuestos solo por espacios', async () => {
  const person = user('candidato');
  await assertFails(setDoc(doc(person, 'opportunities', 'vacia'), { ...opportunity('candidato'), title: '    ' }));
  await assertFails(setDoc(doc(person, 'opportunities', 'vacia2'), { ...opportunity('candidato'), description: '            ' }));
});

test('el titular puede corregir su tipo sin borrar sus datos ni su historial', async () => {
  const person = user('candidato'); const own = doc(person, 'users', 'candidato');
  await assertSucceeds(setDoc(doc(person, 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  await assertFails(updateDoc(own, { accountType: 'company', role: 'worker', organization: 'Negocio' }));
  await assertFails(updateDoc(own, { accountType: 'company', role: 'employer', organization: '' }));
  await assertSucceeds(updateDoc(own, { accountType: 'company', role: 'employer', businessType: 'NEGOCIO', organization: 'Negocio' }));
  await env.withSecurityRulesDisabled(async context => { await setDoc(doc(context.firestore(), 'opportunities', 'segunda'), opportunity('cliente')); });
  await assertFails(setDoc(doc(person, 'opportunities', 'segunda', 'applications', 'candidato'), application('candidato')));
  assert.equal((await getDoc(own)).data().skills, 'Edición');
  await assertSucceeds(updateDoc(own, { accountType: 'person', role: 'worker', businessType: 'PERSONA' }));
  assert.equal((await getDoc(doc(person, 'opportunities', 'oferta', 'applications', 'candidato'))).data().status, 'pending');
});

test('un perfil anterior debe elegir el tipo de cuenta antes de realizar nuevas operaciones', async () => {
  await env.withSecurityRulesDisabled(async context => {
    const { accountType, ...legacy } = profile('otro');
    await setDoc(doc(context.firestore(), 'users', 'otro'), legacy);
  });
  const legacy = user('otro');
  await assertFails(setDoc(doc(legacy, 'opportunities', 'sin-clasificar'), opportunity('otro')));
  await assertSucceeds(updateDoc(doc(legacy, 'users', 'otro'), { accountType: 'person', role: 'worker' }));
  await assertSucceeds(setDoc(doc(legacy, 'opportunities', 'ya-clasificada'), opportunity('otro')));
});

test('una cuenta normal no puede consultar ni alterar registros de moderación', async () => {
  await env.withSecurityRulesDisabled(async context => {
    await setDoc(doc(context.firestore(), 'moderationActions', 'revision'), { action: 'removed' });
  });
  const record = doc(user('candidato'), 'moderationActions', 'revision');
  await assertFails(getDoc(record));
  await assertFails(updateDoc(record, { action: 'kept' }));
  await assertFails(setDoc(doc(user('candidato'), 'moderationActions', 'nueva'), { action: 'removed' }));
});

test('los datos del negocio son privados y admiten solo valores válidos', async () => {
  const own = doc(user('cliente'), 'users', 'cliente');
  await assertSucceeds(updateDoc(own, { businessType: 'NEGOCIO', organization: 'Taller Central', businessSector: 'Fotografía', businessDescription: 'Servicios para eventos' }));
  await assertFails(getDoc(doc(user('candidato'), 'users', 'cliente')));
  await assertFails(updateDoc(doc(user('otro'), 'users', 'cliente'), { businessSector: 'Cambio ajeno' }));
  await assertFails(updateDoc(own, { businessType: 'EMPRESA_VERIFICADA' }));
  await assertFails(updateDoc(own, { organization: '' }));
  await assertFails(updateDoc(own, { businessDescription: 'x'.repeat(501) }));
});

test('la experiencia previa acepta un indicador booleano y conserva compatibilidad', async () => {
  const db = user('cliente');
  await assertSucceeds(setDoc(doc(db, 'opportunities', 'antigua'), opportunity('cliente')));
  await assertSucceeds(setDoc(doc(db, 'opportunities', 'primera'), { ...opportunity('cliente'), noExperienceRequired: true }));
  await assertSucceeds(setDoc(doc(db, 'opportunities', 'hibrida'), { ...opportunity('cliente'), workMode: 'Híbrido' }));
  await assertFails(setDoc(doc(db, 'opportunities', 'modalidad-invalida'), { ...opportunity('cliente'), workMode: 'Inventada' }));
  await assertFails(setDoc(doc(db, 'opportunities', 'invalida'), { ...opportunity('cliente'), noExperienceRequired: 'sí' }));
  await assertSucceeds(updateDoc(doc(db, 'opportunities', 'primera'), { noExperienceRequired: false, updatedAt: serverTimestamp() }));
  await assertFails(updateDoc(doc(db, 'opportunities', 'primera'), { noExperienceRequired: 'no', updatedAt: serverTimestamp() }));
});

test('el negocio solo se comparte cuando coincide con el perfil y puede retirarse de una oferta', async () => {
  const owner = user('cliente');
  await assertSucceeds(updateDoc(doc(owner, 'users', 'cliente'), { organization: 'Taller Central', businessSector: 'Fotografía', businessDescription: 'Servicios para eventos' }));
  const fields = { publicBusinessName: 'Taller Central', publicBusinessSector: 'Fotografía', publicBusinessDescription: 'Servicios para eventos' };
  await assertFails(setDoc(doc(owner, 'opportunities', 'nombre-falso'), { ...opportunity('cliente'), ...fields, publicBusinessName: 'Otro negocio' }));
  await assertFails(setDoc(doc(owner, 'opportunities', 'parcial'), { ...opportunity('cliente'), publicBusinessName: 'Taller Central' }));
  const job = doc(owner, 'opportunities', 'con-negocio');
  await assertSucceeds(setDoc(job, { ...opportunity('cliente'), ...fields }));
  const read = await assertSucceeds(getDoc(doc(user('candidato'), 'opportunities', 'con-negocio')));
  assert.equal(read.data().publicBusinessName, 'Taller Central');
  await assertFails(getDoc(doc(user('candidato'), 'users', 'cliente')));
  await assertFails(updateDoc(job, { publicBusinessDescription: 'Información falsa', updatedAt: serverTimestamp() }));
  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), 'opportunities', 'con-negocio'), { selectedCount: 1 });
  });
  await assertFails(updateDoc(doc(user('otro'), 'opportunities', 'con-negocio'), { publicBusinessName: deleteField(), publicBusinessSector: deleteField(), publicBusinessDescription: deleteField(), updatedAt: serverTimestamp() }));
  await assertFails(updateDoc(job, { publicBusinessName: deleteField(), title: 'Cambio no permitido', updatedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(job, { publicBusinessName: deleteField(), publicBusinessSector: deleteField(), publicBusinessDescription: deleteField(), updatedAt: serverTimestamp() }));
});

test('la experiencia y la referencia requieren la confirmación de ambas partes', async () => {
  await env.withSecurityRulesDisabled(async context => {
    await setDoc(doc(context.firestore(), 'opportunities', 'oferta', 'applications', 'candidato'), { ...application('candidato'), status: 'selected' });
  });
  const applicant = user('candidato');
  const owner = user('cliente');
  const other = user('otro');
  const app = doc(applicant, 'opportunities', 'oferta', 'applications', 'candidato');
  const data = { opportunityId: 'oferta', workerId: 'candidato', authorId: 'cliente', authorName: 'Perfil cliente', title: 'Ayudante de fotografía', text: 'Colaboró con responsabilidad', visible: false, createdAt: serverTimestamp() };
  const ref = doc(owner, 'workReferences', 'oferta_candidato');
  await assertFails(updateDoc(app, { workerConfirmedAt: serverTimestamp() }));
  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), 'opportunities', 'oferta', 'applications', 'candidato'), { status: 'completed' });
  });
  await assertFails(setDoc(ref, data));
  await assertFails(updateDoc(doc(other, 'opportunities', 'oferta', 'applications', 'candidato'), { workerConfirmedAt: serverTimestamp() }));
  await assertFails(updateDoc(app, { workerConfirmedAt: serverTimestamp(), status: 'pending' }));
  await assertSucceeds(updateDoc(app, { workerConfirmedAt: serverTimestamp() }));
  await assertFails(updateDoc(app, { workerConfirmedAt: serverTimestamp() }));
  await assertFails(setDoc(doc(other, 'workReferences', 'oferta_candidato'), { ...data, authorId: 'otro' }));
  await assertFails(setDoc(ref, { ...data, visible: true }));
  await assertSucceeds(setDoc(ref, data));
  await assertFails(getDoc(doc(other, 'workReferences', 'oferta_candidato')));
  await assertSucceeds(getDoc(doc(applicant, 'workReferences', 'oferta_candidato')));
  await assertFails(updateDoc(ref, { text: 'Texto modificado sin autorización' }));
  await assertSucceeds(updateDoc(doc(applicant, 'workReferences', 'oferta_candidato'), { visible: true }));
  await assertSucceeds(getDoc(doc(other, 'workReferences', 'oferta_candidato')));
  await assertSucceeds(getDocs(query(collection(other, 'workReferences'), where('workerId', '==', 'candidato'), where('visible', '==', true))));
  await assertSucceeds(updateDoc(doc(applicant, 'workReferences', 'oferta_candidato'), { visible: false }));
  const dispute = { referenceId: 'oferta_candidato', workerId: 'candidato', details: 'La descripción no coincide con lo ocurrido', status: 'open', createdAt: serverTimestamp() };
  await assertFails(setDoc(doc(other, 'referenceDisputes', 'oferta_candidato'), { ...dispute, workerId: 'otro' }));
  await assertSucceeds(setDoc(doc(applicant, 'referenceDisputes', 'oferta_candidato'), dispute));
  await assertFails(updateDoc(doc(applicant, 'referenceDisputes', 'oferta_candidato'), { details: 'cambiado' }));
  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), 'referenceDisputes', 'oferta_candidato'), { status: 'resolved', resolution: 'hide' });
  });
  await assertFails(updateDoc(doc(applicant, 'workReferences', 'oferta_candidato'), { visible: true }));
});

test('recorrido completo de postulación, confirmación y referencia compartida', async () => {
  const worker = user('candidato');
  const owner = user('cliente');
  const job = doc(owner, 'opportunities', 'oferta');
  const appOwner = doc(owner, 'opportunities', 'oferta', 'applications', 'candidato');
  const appWorker = doc(worker, 'opportunities', 'oferta', 'applications', 'candidato');
  await assertSucceeds(setDoc(appWorker, application('candidato')));
  await assertSucceeds(runTransaction(owner, async tx => {
    await tx.get(job);
    await tx.get(appOwner);
    tx.update(job, { selectedCount: 1, lastSelectedApplicantId: 'candidato' });
    tx.update(appOwner, { status: 'selected', selectedAt: serverTimestamp() });
  }));
  await assertSucceeds(updateDoc(appOwner, { status: 'completed', completedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(appWorker, { workerConfirmedAt: serverTimestamp() }));
  await assertSucceeds(setDoc(doc(owner, 'workReferences', 'oferta_candidato'), {
    opportunityId: 'oferta', workerId: 'candidato', authorId: 'cliente', authorName: 'Perfil cliente',
    title: 'Ayudante de fotografía', text: 'Cumplió con las tareas acordadas', visible: false, createdAt: serverTimestamp(),
  }));
  await assertSucceeds(updateDoc(doc(worker, 'workReferences', 'oferta_candidato'), { visible: true }));
  await assertSucceeds(getDoc(doc(user('otro'), 'workReferences', 'oferta_candidato')));
});

test('cerrar, revisar y cancelar selección conserva el conteo de vacantes', async () => {
  const worker = user('candidato'), owner = user('cliente'), other = user('otro');
  const job = doc(owner, 'opportunities', 'oferta');
  const appOwner = doc(owner, 'opportunities', 'oferta', 'applications', 'candidato');
  const appWorker = doc(worker, 'opportunities', 'oferta', 'applications', 'candidato');
  await assertSucceeds(setDoc(appWorker, application('candidato')));
  await assertFails(updateDoc(doc(other, 'opportunities', 'oferta'), { status: 'closed', statusChangedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(job, { status: 'closed', statusChangedAt: serverTimestamp() }));
  await assertFails(setDoc(doc(other, 'opportunities', 'oferta', 'applications', 'otro'), application('otro')));
  await assertFails(updateDoc(appWorker, { status: 'reviewing', reviewedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(appOwner, { status: 'reviewing', reviewedAt: serverTimestamp() }));
  await assertSucceeds(runTransaction(owner, async tx => {
    await tx.get(job); await tx.get(appOwner);
    tx.update(job, { selectedCount: 1, lastSelectedApplicantId: 'candidato' });
    tx.update(appOwner, { status: 'selected', selectedAt: serverTimestamp() });
  }));
  await assertFails(updateDoc(job, { status: 'published', statusChangedAt: serverTimestamp() }));
  await assertFails(updateDoc(appOwner, { status: 'cancelled', decisionAt: serverTimestamp() }));
  await assertFails(updateDoc(job, { selectedCount: 0, lastCancelledApplicantId: 'candidato' }));
  await assertSucceeds(runTransaction(owner, async tx => {
    await tx.get(job); await tx.get(appOwner);
    tx.update(job, { selectedCount: 0, lastCancelledApplicantId: 'candidato' });
    tx.update(appOwner, { status: 'cancelled', decisionAt: serverTimestamp() });
  }));
  await assertFails(updateDoc(appWorker, { status: 'pending', createdAt: serverTimestamp(), selectedAt: deleteField(), reviewedAt: deleteField(), decisionAt: deleteField() }));
  await assertSucceeds(updateDoc(job, { status: 'published', statusChangedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(appWorker, { status: 'pending', createdAt: serverTimestamp(), selectedAt: deleteField(), reviewedAt: deleteField(), decisionAt: deleteField() }));
});

test('solo el empleador decide revisar o no seleccionar una postulación', async () => {
  const worker = user('candidato'), owner = user('cliente');
  const appWorker = doc(worker, 'opportunities', 'oferta', 'applications', 'candidato');
  const appOwner = doc(owner, 'opportunities', 'oferta', 'applications', 'candidato');
  await assertSucceeds(setDoc(appWorker, application('candidato')));
  await assertFails(updateDoc(appWorker, { status: 'rejected', decisionAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(appOwner, { status: 'rejected', decisionAt: serverTimestamp() }));
  await assertFails(updateDoc(appWorker, { status: 'pending', createdAt: serverTimestamp(), decisionAt: deleteField() }));
});

test('acepta documentos extranjeros válidos sin compartirlos en la postulación', async () => {
  const db = user('candidato');
  const own = doc(db, 'users', 'candidato');
  await assertSucceeds(updateDoc(own, { documentType: 'CE', dni: '12345678901' }));
  await assertFails(updateDoc(own, { documentType: 'CE', dni: 'ABC123' }));
  await assertSucceeds(setDoc(doc(db, 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  await assertFails(getDoc(doc(user('cliente'), 'users', 'candidato')));
  await assertSucceeds(updateDoc(own, { documentType: 'PASAPORTE', dni: 'AB1234567' }));
  await assertFails(updateDoc(own, { documentType: 'PASAPORTE', dni: 'A'.repeat(16) }));
  await assertFails(updateDoc(own, { documentType: 'OTRO', dni: '12345678' }));
});

test('oportunidades publicadas pueden consultarse por cuentas autenticadas', async () => {
  const db = user('candidato');
  await assertSucceeds(getDoc(doc(db, 'opportunities', 'oferta')));
  await assertSucceeds(getDocs(query(collection(db, 'opportunities'), where('status', '==', 'published'))));
  await assertFails(getDocs(collection(db, 'opportunities')));
});

test('solo se crean oportunidades propias y con campos válidos', async () => {
  const db = user('cliente');
  await assertSucceeds(setDoc(doc(db, 'opportunities', 'valida'), opportunity('cliente')));
  await assertFails(setDoc(doc(db, 'opportunities', 'suplantada'), opportunity('otro')));
  await assertFails(setDoc(doc(db, 'opportunities', 'nombre-falso'), { ...opportunity('cliente'), ownerName: 'Otro nombre' }));
  await assertFails(setDoc(doc(db, 'opportunities', 'incompleta'), { ...opportunity('cliente'), title: '' }));
  await assertFails(setDoc(doc(db, 'opportunities', 'vacantes'), { ...opportunity('cliente'), vacancies: 0 }));
  await assertFails(setDoc(doc(db, 'opportunities', 'estado'), { ...opportunity('cliente'), status: 'closed' }));
  await assertFails(setDoc(doc(db, 'opportunities', 'extra'), { ...opportunity('cliente'), verified: true }));
  await assertFails(setDoc(doc(user('sinperfil'), 'opportunities', 'sin-perfil'), opportunity('sinperfil')));
  await assertSucceeds(setDoc(doc(user('candidato'), 'opportunities', 'persona-publica'), opportunity('candidato')));
});

test('ninguna cuenta altera vacantes, estado o dueño en esta etapa', async () => {
  await assertFails(updateDoc(doc(user('cliente'), 'opportunities', 'oferta'), { vacancies: 10 }));
  await assertFails(updateDoc(doc(user('cliente'), 'opportunities', 'oferta'), { status: 'closed' }));
  await assertFails(updateDoc(doc(user('otro'), 'opportunities', 'oferta'), { ownerId: 'otro' }));
});

test('la postulación exige identidad propia y no puede duplicarse', async () => {
  const candidate = user('candidato');
  const ref = doc(candidate, 'opportunities', 'oferta', 'applications', 'candidato');
  await assertSucceeds(setDoc(ref, application('candidato')));
  await assertFails(setDoc(ref, application('candidato')));
  await assertFails(setDoc(doc(candidate, 'opportunities', 'oferta', 'applications', 'otro'), application('otro')));
  await assertFails(setDoc(doc(user('otro'), 'opportunities', 'oferta', 'applications', 'otro'), { ...application('otro'), applicantName: 'Nombre ajeno' }));
  await assertFails(setDoc(doc(user('cliente'), 'opportunities', 'oferta', 'applications', 'cliente'), application('cliente')));
  await assertFails(setDoc(doc(user('otro'), 'opportunities', 'inexistente', 'applications', 'otro'), application('otro')));
});

test('dos selecciones simultáneas no pueden cubrir la misma vacante', async () => {
  for (const uid of ['candidato', 'otro']) {
    await assertSucceeds(setDoc(doc(user(uid), 'opportunities', 'oferta', 'applications', uid), application(uid)));
  }
  const db = user('cliente');
  const job = doc(db, 'opportunities', 'oferta');
  const select = (uid) => runTransaction(db, async (transaction) => {
    const current = await transaction.get(job);
    transaction.update(job, { selectedCount: current.data().selectedCount + 1, lastSelectedApplicantId: uid });
    transaction.update(doc(db, 'opportunities', 'oferta', 'applications', uid), { status: 'selected', selectedAt: serverTimestamp() });
  });
  const results = await Promise.allSettled([select('candidato'), select('otro')]);
  if (results.filter((r) => r.status === 'fulfilled').length !== 1) throw new Error('La vacante debe asignarse una sola vez');
  const final = await getDoc(job);
  if (final.data().selectedCount !== 1) throw new Error('El conteo de seleccionados es incorrecto');
});

test('no se aceptan postulaciones nuevas cuando las vacantes están cubiertas', async () => {
  await assertSucceeds(setDoc(doc(user('candidato'), 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  const db = user('cliente');
  const batch = writeBatch(db);
  batch.update(doc(db, 'opportunities', 'oferta'), { selectedCount: 1, lastSelectedApplicantId: 'candidato' });
  batch.update(doc(db, 'opportunities', 'oferta', 'applications', 'candidato'), { status: 'selected', selectedAt: serverTimestamp() });
  await assertSucceeds(batch.commit());
  await assertFails(setDoc(doc(user('otro'), 'opportunities', 'oferta', 'applications', 'otro'), application('otro')));
});

test('postulaciones solo las leen su titular y el dueño de la oportunidad', async () => {
  const path = ['opportunities', 'oferta', 'applications', 'candidato'];
  await assertSucceeds(setDoc(doc(user('candidato'), ...path), application('candidato')));
  await assertSucceeds(getDoc(doc(user('candidato'), ...path)));
  await assertSucceeds(getDoc(doc(user('cliente'), ...path)));
  await assertSucceeds(getDocs(collection(user('cliente'), 'opportunities', 'oferta', 'applications')));
  await assertFails(getDoc(doc(user('otro'), ...path)));
  await assertFails(getDocs(collection(user('otro'), 'opportunities', 'oferta', 'applications')));
  await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(), ...path)));
  await assertSucceeds(getDocs(query(collectionGroup(user('candidato'), 'applications'), where('applicantId', '==', 'candidato'))));
  await assertFails(getDocs(collectionGroup(user('otro'), 'applications')));
});

test('no se pueden falsificar estados ni seleccionar sin actualizar las vacantes', async () => {
  const path = ['opportunities', 'oferta', 'applications', 'candidato'];
  await assertSucceeds(setDoc(doc(user('candidato'), ...path), application('candidato')));
  await assertFails(updateDoc(doc(user('cliente'), ...path), { status: 'selected' }));
  await assertFails(updateDoc(doc(user('candidato'), ...path), { status: 'selected' }));
  await assertFails(setDoc(doc(user('otro'), 'opportunities', 'oferta', 'applications', 'otro'), { ...application('otro'), status: 'selected' }));
});

test('solo el dueño selecciona de forma atómica y no supera las vacantes', async () => {
  await assertSucceeds(setDoc(doc(user('candidato'), 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  await assertSucceeds(setDoc(doc(user('otro'), 'opportunities', 'oferta', 'applications', 'otro'), application('otro')));
  const db = user('cliente');
  const job = doc(db, 'opportunities', 'oferta');
  const first = doc(db, 'opportunities', 'oferta', 'applications', 'candidato');
  const batch = writeBatch(db);
  batch.update(job, { selectedCount: 1, lastSelectedApplicantId: 'candidato' });
  batch.update(first, { status: 'selected', selectedAt: serverTimestamp() });
  await assertSucceeds(batch.commit());
  const second = writeBatch(db);
  second.update(job, { selectedCount: 2, lastSelectedApplicantId: 'otro' });
  second.update(doc(db, 'opportunities', 'oferta', 'applications', 'otro'), { status: 'selected', selectedAt: serverTimestamp() });
  await assertFails(second.commit());
});

test('solo quien publica puede finalizar un trabajo seleccionado', async () => {
  await assertSucceeds(setDoc(doc(user('candidato'), 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  const db = user('cliente');
  const job = doc(db, 'opportunities', 'oferta');
  const app = doc(db, 'opportunities', 'oferta', 'applications', 'candidato');
  const batch = writeBatch(db);
  batch.update(job, { selectedCount: 1, lastSelectedApplicantId: 'candidato' });
  batch.update(app, { status: 'selected', selectedAt: serverTimestamp() });
  await assertSucceeds(batch.commit());
  await assertFails(updateDoc(doc(user('candidato'), 'opportunities', 'oferta', 'applications', 'candidato'), { status: 'completed', completedAt: serverTimestamp() }));
  await assertFails(updateDoc(doc(user('otro'), 'opportunities', 'oferta', 'applications', 'candidato'), { status: 'completed', completedAt: serverTimestamp() }));
  await assertFails(updateDoc(app, { status: 'completed', completedAt: serverTimestamp(), paid: true }));
  await assertSucceeds(updateDoc(app, { status: 'completed', completedAt: serverTimestamp() }));
  await assertFails(updateDoc(app, { status: 'completed', completedAt: serverTimestamp() }));
});

test('los reportes son privados, válidos y no se duplican', async () => {
  const db = user('candidato');
  const ref = doc(db, 'reports', 'candidato_oferta');
  const report = { reporterId: 'candidato', opportunityId: 'oferta', reason: 'Seguridad', details: 'Solicitan datos sin explicar su uso', status: 'open', createdAt: serverTimestamp() };
  await assertFails(setDoc(doc(db, 'reports', 'candidato_otra'), { ...report, opportunityId: 'otra' }));
  await assertFails(setDoc(doc(db, 'reports', 'otro_oferta'), report));
  await assertFails(setDoc(ref, { ...report, details: 'corto' }));
  await assertFails(setDoc(ref, { ...report, details: '          ' }));
  await assertFails(setDoc(ref, { ...report, opportunityTitle: 'Título inventado' }));
  await assertFails(setDoc(doc(user('cliente'), 'reports', 'cliente_oferta'), { ...report, reporterId: 'cliente' }));
  await assertSucceeds(setDoc(ref, { ...report, opportunityTitle: 'Ayudante de fotografía' }));
  await assertFails(setDoc(ref, report));
  await assertSucceeds(getDoc(ref));
  await assertFails(getDoc(doc(user('otro'), 'reports', 'candidato_oferta')));
  await assertSucceeds(getDocs(query(collection(db, 'reports'), where('reporterId', '==', 'candidato'), limit(50))));
  await assertFails(getDocs(query(collection(db, 'reports'), where('reporterId', '==', 'otro'), limit(50))));
  await assertFails(getDocs(collection(user('otro'), 'reports')));
});


test('el bloqueo de eliminación impide nuevas escrituras y postulaciones a la oferta', async () => {
  await env.withSecurityRulesDisabled(async context => {
    await setDoc(doc(context.firestore(), 'deletionJobs', 'cliente'), { startedAt: serverTimestamp() });
  });
  await assertFails(updateDoc(doc(user('cliente'), 'users', 'cliente'), { displayName: 'Otro nombre' }));
  await assertFails(setDoc(doc(user('cliente'), 'opportunities', 'nueva'), opportunity('cliente')));
  await assertFails(setDoc(doc(user('candidato'), 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  await assertFails(setDoc(doc(user('cliente'), 'deletionJobs', 'cliente'), { startedAt: serverTimestamp() }));
});

test('solo el responsable edita u oculta una oferta sin selección y se conserva la postulación', async () => {
  const owner = user('cliente');
  const job = doc(owner, 'opportunities', 'oferta');
  await assertFails(updateDoc(doc(user('otro'), 'opportunities', 'oferta'), { title: 'Oferta alterada', updatedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(job, { title: 'Ayudante de diseño', updatedAt: serverTimestamp() }));
  await assertFails(updateDoc(job, { ownerId: 'otro', updatedAt: serverTimestamp() }));
  await assertSucceeds(setDoc(doc(user('candidato'), 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  await assertSucceeds(updateDoc(job, { status: 'removed', removedAt: serverTimestamp() }));
  await assertFails(getDoc(doc(user('otro'), 'opportunities', 'oferta')));
  await assertSucceeds(getDoc(doc(user('candidato'), 'opportunities', 'oferta')));
  await assertSucceeds(getDoc(job));
  await assertSucceeds(getDocs(query(collection(owner, 'opportunities'), where('ownerId', '==', 'cliente'))));
});

test('el postulante retira su candidatura y puede volver a postular', async () => {
  const ref = doc(user('candidato'), 'opportunities', 'oferta', 'applications', 'candidato');
  await assertSucceeds(setDoc(ref, application('candidato')));
  await assertFails(updateDoc(doc(user('otro'), 'opportunities', 'oferta', 'applications', 'candidato'), { status: 'withdrawn', withdrawnAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(ref, { status: 'withdrawn', withdrawnAt: serverTimestamp() }));
  const { deleteField } = await import('firebase/firestore');
  await assertSucceeds(updateDoc(ref, { status: 'pending', createdAt: serverTimestamp(), withdrawnAt: deleteField(), applicantName: 'Perfil candidato' }));
});

test('no se puede reactivar una postulación en una oferta propia', async () => {
  await env.withSecurityRulesDisabled(async context => {
    const db = context.firestore();
    await setDoc(doc(db, 'opportunities', 'propia'), opportunity('candidato'));
    await setDoc(doc(db, 'opportunities', 'propia', 'applications', 'candidato'), {
      ...application('candidato'), status: 'withdrawn', withdrawnAt: serverTimestamp(),
    });
  });
  const ref = doc(user('candidato'), 'opportunities', 'propia', 'applications', 'candidato');
  await assertFails(updateDoc(ref, { status: 'pending', createdAt: serverTimestamp(), withdrawnAt: deleteField() }));
});

test('retirar una selección libera la vacante en una transacción', async () => {
  const candidate = user('candidato');
  const ref = doc(candidate, 'opportunities', 'oferta', 'applications', 'candidato');
  await assertSucceeds(setDoc(ref, application('candidato')));
  const owner = user('cliente');
  await assertSucceeds(runTransaction(owner, async tx => {
    const job = doc(owner, 'opportunities', 'oferta');
    const app = doc(owner, 'opportunities', 'oferta', 'applications', 'candidato');
    await tx.get(job); await tx.get(app);
    tx.update(job, { selectedCount: 1, lastSelectedApplicantId: 'candidato' });
    tx.update(app, { status: 'selected', selectedAt: serverTimestamp() });
  }));
  await assertFails(updateDoc(ref, { status: 'withdrawn', withdrawnAt: serverTimestamp() }));
  await assertSucceeds(runTransaction(candidate, async tx => {
    const job = doc(candidate, 'opportunities', 'oferta');
    await tx.get(job); await tx.get(ref);
    tx.update(job, { selectedCount: 0, lastWithdrawnApplicantId: 'candidato' });
    tx.update(ref, { status: 'withdrawn', withdrawnAt: serverTimestamp() });
  }));
});

test('la postulación requiere habilidades y disponibilidad en el perfil', async () => {
  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), 'users', 'candidato'), { skills: '', availability: '' });
  });
  await assertFails(setDoc(doc(user('candidato'), 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
});

test('una oportunidad retirada no permite seleccionar postulantes', async () => {
  const owner = user('cliente');
  await assertSucceeds(setDoc(doc(user('candidato'), 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  await assertSucceeds(updateDoc(doc(owner, 'opportunities', 'oferta'), { status: 'removed', removedAt: serverTimestamp() }));
  await assertFails(runTransaction(owner, async tx => {
    const job = doc(owner, 'opportunities', 'oferta');
    const app = doc(owner, 'opportunities', 'oferta', 'applications', 'candidato');
    await tx.get(job); await tx.get(app);
    tx.update(job, { selectedCount: 1, lastSelectedApplicantId: 'candidato' });
    tx.update(app, { status: 'selected', selectedAt: serverTimestamp() });
  }));
});

test('los datos compartidos deben corresponder al perfil del postulante', async () => {
  const ref = doc(user('candidato'), 'opportunities', 'oferta', 'applications', 'candidato');
  await assertFails(setDoc(ref, { ...application('candidato'), applicantSkills: 'Datos de otra persona' }));
});

test('los mensajes solo son visibles y enviables por participantes de la postulación', async () => {
  const candidate = user('candidato');
  const owner = user('cliente');
  const stranger = user('otro');
  const app = doc(candidate, 'opportunities', 'oferta', 'applications', 'candidato');
  await assertSucceeds(setDoc(app, application('candidato')));
  const path = ['opportunities', 'oferta', 'applications', 'candidato', 'messages'];
  const message = (uid) => ({ senderId: uid, text: 'Hola, coordinemos', createdAt: serverTimestamp() });
  await assertSucceeds(setDoc(doc(candidate, ...path, 'a'), message('candidato')));
  await assertSucceeds(setDoc(doc(owner, ...path, 'b'), message('cliente')));
  await assertSucceeds(getDocs(collection(candidate, ...path)));
  await assertSucceeds(getDocs(collection(owner, ...path)));
  await assertFails(getDocs(collection(stranger, ...path)));
  await assertFails(setDoc(doc(stranger, ...path, 'c'), message('otro')));
  await assertFails(setDoc(doc(candidate, ...path, 'd'), message('cliente')));
  await assertFails(setDoc(doc(candidate, ...path, 'e'), { ...message('candidato'), text: '   ' }));
  await assertFails(updateDoc(doc(candidate, ...path, 'a'), { text: 'Alterado' }));
  await assertSucceeds(updateDoc(app, { status: 'withdrawn', withdrawnAt: serverTimestamp() }));
  await assertFails(setDoc(doc(candidate, ...path, 'f'), message('candidato')));
  await assertSucceeds(getDocs(collection(candidate, ...path)));
});

test('solo participantes pueden reportar una conversación y consultar sus propios reportes', async () => {
  const applicant = user('candidato'), owner = user('cliente'), other = user('otro');
  await assertSucceeds(setDoc(doc(applicant, 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  const report = (uid) => ({
    reporterId: uid, opportunityId: 'oferta', applicantId: 'candidato',
    reason: 'Solicitud sospechosa', details: 'Pidió un pago para continuar',
    status: 'open', createdAt: serverTimestamp(),
  });
  const workerRef = doc(applicant, 'conversationReports', 'candidato_oferta_candidato');
  await assertFails(setDoc(doc(other, 'conversationReports', 'otro_oferta_candidato'), report('otro')));
  await assertFails(setDoc(doc(applicant, 'conversationReports', 'id-falso'), report('otro')));
  await assertFails(setDoc(workerRef, { ...report('candidato'), reason: 'invalido' }));
  await assertSucceeds(setDoc(workerRef, report('candidato')));
  await assertSucceeds(setDoc(doc(owner, 'conversationReports', 'cliente_oferta_candidato'), report('cliente')));
  await assertFails(setDoc(workerRef, report('candidato')));
  await assertSucceeds(getDoc(workerRef));
  await assertFails(getDoc(doc(other, 'conversationReports', 'candidato_oferta_candidato')));
  await assertFails(updateDoc(workerRef, { status: 'resolved' }));
  await assertSucceeds(getDocs(query(collection(applicant, 'conversationReports'), where('reporterId', '==', 'candidato'), limit(50))));
  await assertFails(getDocs(query(collection(applicant, 'conversationReports'), where('reporterId', '==', 'candidato'))));
  await env.withSecurityRulesDisabled(async context => {
    await setDoc(doc(context.firestore(), 'deletionJobs', 'cliente'), { started: true });
  });
  await assertFails(setDoc(doc(applicant, 'conversationReports', 'durante-eliminacion'), report('candidato')));
});

test('el documento de identidad es opcional (Fase 9)', async () => {
  const { dni, ...withoutDocument } = profile('sindoc');
  await assertSucceeds(setDoc(doc(user('sindoc'), 'users', 'sindoc'), withoutDocument));
  await assertSucceeds(setDoc(doc(user('vacio'), 'users', 'vacio'), { ...profile('vacio'), dni: '' }));
  await assertSucceeds(updateDoc(doc(user('vacio'), 'users', 'vacio'), { dni: '12345678', documentType: 'DNI' }));
  await assertSucceeds(updateDoc(doc(user('vacio'), 'users', 'vacio'), { dni: '' }));
  await assertFails(updateDoc(doc(user('vacio'), 'users', 'vacio'), { dni: '1234' }));
});


test('publicar y postular requieren correo verificado incluso con perfil completo', async () => {
  const unverified = env.authenticatedContext('candidato', { email: 'candidato@example.invalid', email_verified: false }).firestore();
  await assertSucceeds(getDoc(doc(unverified, 'opportunities', 'oferta')));
  await assertFails(setDoc(doc(unverified, 'opportunities', 'sin-verificar'), opportunity('candidato')));
  await assertFails(setDoc(doc(unverified, 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
  await assertSucceeds(setDoc(doc(user('candidato'), 'opportunities', 'oferta', 'applications', 'candidato'), application('candidato')));
});


test('la nacionalidad es opcional y conserva límite y tipo', async () => {
  const ref = doc(user('candidato'), 'users', 'candidato');
  await assertSucceeds(updateDoc(ref, { nationality: '' }));
  await assertSucceeds(updateDoc(ref, { nationality: 'Peruana' }));
  await assertFails(updateDoc(ref, { nationality: 'x'.repeat(81) }));
  await assertFails(updateDoc(ref, { nationality: 123 }));
});


test('sesión anónima solo lee ofertas publicadas sin acceder a perfiles ni escribir', async () => {
  const guest = env.authenticatedContext('visitante', { firebase: { sign_in_provider: 'anonymous' } }).firestore();
  await assertSucceeds(getDoc(doc(guest, 'opportunities', 'oferta')));
  await assertSucceeds(getDocs(query(collection(guest, 'opportunities'), where('status', '==', 'published'))));
  await assertFails(getDoc(doc(guest, 'users', 'cliente')));
  await assertFails(setDoc(doc(guest, 'opportunities', 'nueva'), opportunity('visitante')));
  await assertFails(setDoc(doc(guest, 'opportunities', 'oferta', 'applications', 'visitante'), application('visitante')));
  await assertFails(setDoc(doc(guest, 'users', 'visitante'), profile('visitante')));
});


test('solo moderación concede verificación y la solicitud es privada', async () => {
  const owner = user('cliente');
  const request = doc(owner, 'companyVerificationRequests', 'cliente');
  const value = { ownerId: 'cliente', organization: 'Empresa de prueba', kind: 'ruc', value: '20100047218', status: 'pending', requestedAt: serverTimestamp() };
  await assertSucceeds(setDoc(request, value));
  await assertSucceeds(getDoc(request));
  await assertFails(getDoc(doc(user('otro'), 'companyVerificationRequests', 'cliente')));
  await assertFails(updateDoc(request, { status: 'approved' }));
  await assertFails(setDoc(doc(owner, 'companyVerifications', 'cliente'), { status: 'approved', organization: 'Empresa de prueba' }));
});


test('la primera oferta queda privada y solo moderación puede publicarla', async () => {
  await env.withSecurityRulesDisabled(async context => { await deleteDoc(doc(context.firestore(), 'publisherTrust', 'cliente')); });
  const owner = user('cliente');
  const pending = doc(owner, 'opportunities', 'primera');
  await assertFails(setDoc(pending, opportunity('cliente')));
  await assertSucceeds(setDoc(pending, { ...opportunity('cliente'), status: 'review' }));
  await assertSucceeds(getDoc(pending));
  await assertFails(getDoc(doc(user('otro'), 'opportunities', 'primera')));
  await assertFails(updateDoc(pending, { status: 'published', statusChangedAt: serverTimestamp() }));
  await assertFails(setDoc(doc(owner, 'publisherTrust', 'cliente'), { approved: true }));
});


const careerExperience = () => ({ schemaVersion: 1, createdAt: serverTimestamp(), updatedAt: serverTimestamp(), role: 'Apoyo en edición', organization: '', start: '', end: '', current: false, tasks: ['Edición de dos videos'], achievements: [], skillIds: [], evidenceIds: [], origin: 'DECLARED', sourceId: '' });
test('experiencias privadas, origen comprobado y todos los elementos validados', async () => {
  const ref = doc(user('candidato'), 'users', 'candidato', 'experiences', 'propia');
  await assertSucceeds(setDoc(ref, careerExperience()));
  await assertFails(getDoc(doc(user('cliente'), 'users', 'candidato', 'experiences', 'propia')));
  await assertFails(setDoc(doc(user('otro'), 'users', 'candidato', 'experiences', 'ajena'), careerExperience()));
  await assertFails(setDoc(ref, { ...careerExperience(), origin: 'CONFIRMED', sourceId: 'oferta' }));
  await assertFails(setDoc(ref, { ...careerExperience(), tasks: ['Bien', 123] }));
  await assertFails(setDoc(ref, { ...careerExperience(), evidenceIds: ['inexistente'] }));
});
test('requisitos solo del autor y confirmados, con lectura para postulantes', async () => {
  const db = user('cliente');
  const ref = doc(db, 'opportunities', 'oferta', 'requirements', 'requisito');
  const data = { schemaVersion: 1, createdAt: serverTimestamp(), updatedAt: serverTimestamp(), text: 'Disponibilidad los sábados', kind: 'MUST', category: 'AVAILABILITY', evidenceExpected: '', sourceQuote: '', confirmedByPublisher: true };
  const batch = writeBatch(db);
  batch.update(doc(db, 'opportunities', 'oferta'), { updatedAt: serverTimestamp() });
  batch.set(ref, data);
  await assertSucceeds(batch.commit());
  await assertSucceeds(getDoc(doc(user('candidato'), 'opportunities', 'oferta', 'requirements', 'requisito')));
  await assertFails(setDoc(doc(user('otro'), 'opportunities', 'oferta', 'requirements', 'ajeno'), data));
  await assertFails(setDoc(doc(user('cliente'), 'opportunities', 'oferta', 'requirements', 'sin-confirmar'), { ...data, confirmedByPublisher: false }));
});


test('la migración se registra una sola vez sin permitir marcas ajenas', async () => {
  const path = ['users', 'candidato', 'careerMetadata', 'legacyMigration'];
  const marker = { schemaVersion: 1, status: 'imported', checkedAt: serverTimestamp() };
  await assertFails(setDoc(doc(user('otro'), ...path), marker));
  await assertSucceeds(setDoc(doc(user('candidato'), ...path), marker));
  await assertFails(updateDoc(doc(user('candidato'), ...path), { status: 'preserved' }));
});


test('condiciones estructuradas validan listas, meses y contradicciones', async () => {
  const db = user('cliente');
  const data = { ...opportunity('cliente'), contractType: 'Plazo fijo', jornada: 'Tiempo parcial', minimumEducation: 'Secundaria', experienceMonths: 6 };
  await assertSucceeds(setDoc(doc(db, 'opportunities', 'condiciones'), data));
  await assertFails(setDoc(doc(db, 'opportunities', 'meses-negativos'), { ...data, experienceMonths: -1 }));
  await assertFails(setDoc(doc(db, 'opportunities', 'meses-texto'), { ...data, experienceMonths: '6' }));
  await assertFails(setDoc(doc(db, 'opportunities', 'contradiccion'), { ...data, noExperienceRequired: true }));
  await assertFails(setDoc(doc(db, 'opportunities', 'jornada-ajena'), { ...data, jornada: 'Cualquiera inventada' }));
});


test('los datos complementarios son privados y validan todos sus elementos', async () => {
  const ref = doc(user('candidato'), 'users', 'candidato', 'careerMetadata', 'details');
  const data = { schemaVersion: 1, updatedAt: serverTimestamp(), photoPath: '', languages: [{ id: 'idioma', name: 'Inglés', level: 'B1' }], certifications: [], links: [{ id: 'portafolio', label: 'Portafolio', url: 'https://example.com/portfolio' }] };
  await assertSucceeds(setDoc(ref, data));
  await assertFails(getDoc(doc(user('cliente'), 'users', 'candidato', 'careerMetadata', 'details')));
  await assertFails(setDoc(ref, { ...data, languages: [...data.languages, { id: 'inventado', name: 'Idioma', level: 'Certificado automáticamente' }] }));
  await assertFails(setDoc(ref, { ...data, links: [{ id: 'inseguro', label: 'Enlace', url: 'javascript:alert(1)' }] }));
  await assertFails(setDoc(ref, { ...data, photoPath: 'otro/12345678.jpg' }));
});

const confirmedRequirement = () => ({ schemaVersion: 1, text: 'Puntualidad', kind: 'NICE', category: 'SKILL', evidenceExpected: '', sourceQuote: 'Puntualidad', confirmedByPublisher: true, createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
test('los criterios confirmados se crean con su oferta en un lote y terceros no escriben', async () => {
  const db = user('cliente');
  const batch = writeBatch(db);
  batch.set(doc(db, 'opportunities', 'con-criterios'), opportunity('cliente'));
  batch.set(doc(db, 'opportunities', 'con-criterios', 'requirements', 'puntualidad'), confirmedRequirement());
  await assertSucceeds(batch.commit());
  await assertSucceeds(getDoc(doc(user('otro'), 'opportunities', 'con-criterios', 'requirements', 'puntualidad')));
  await assertFails(setDoc(doc(user('otro'), 'opportunities', 'con-criterios', 'requirements', 'ajeno'), confirmedRequirement()));
});
test('no se aceptan propuestas de IA sin confirmar ni criterios sin actualizar su oferta', async () => {
  const db = user('cliente');
  const batch = writeBatch(db);
  batch.update(doc(db, 'opportunities', 'oferta'), { updatedAt: serverTimestamp() });
  batch.set(doc(db, 'opportunities', 'oferta', 'requirements', 'sin-confirmar'), { ...confirmedRequirement(), confirmedByPublisher: false });
  await assertFails(batch.commit());
  await assertFails(setDoc(doc(db, 'opportunities', 'oferta', 'requirements', 'fuera-de-lote'), confirmedRequirement()));
});

const screeningQuestion = () => ({ id: 'sabados', prompt: '¿Puedes trabajar los sábados?', type: 'BOOLEAN', required: true, eliminatory: true, expectedAnswer: 'Sí' });
test('preguntas limitadas a tres y respuestas vinculadas a las preguntas publicadas', async () => {
  const db = user('cliente');
  const q = screeningQuestion();
  await assertSucceeds(setDoc(doc(db, 'opportunities', 'con-preguntas'), { ...opportunity('cliente'), screeningQuestions: [q] }));
  await assertFails(setDoc(doc(db, 'opportunities', 'demasiadas'), { ...opportunity('cliente'), screeningQuestions: Array.from({ length: 4 }, (_, i) => ({ ...q, id: 'q' + i })) }));
  const target = doc(user('otro'), 'opportunities', 'con-preguntas', 'applications', 'otro');
  await assertFails(setDoc(target, application('otro')));
  await assertFails(setDoc(target, { ...application('otro'), screeningQuestions: [q], screeningAnswers: [{ questionId: q.id, value: 'Tal vez' }] }));
  await assertSucceeds(setDoc(target, { ...application('otro'), screeningQuestions: [q], screeningAnswers: [{ questionId: q.id, value: 'No' }] }));
  await assertFails(updateDoc(target, { screeningAnswers: [{ questionId: q.id, value: 'Sí' }] }));
});

const candidacySnapshot = () => { const job = opportunity('cliente'); return { submissionId: '12345678-1234-1234-1234-123456789012', presentation: 'Puedo apoyar con edición', availabilityConfirmed: true, reviewed: true, cvLabel: '',
  reviewedConditions: { title: job.title, location: job.location, pay: job.pay, duration: job.duration, requirements: job.requirements, workMode: '', minimumEducation: '', jornada: '' } }; };
test('la candidatura exige revisión y condiciones actuales y no puede editarse tras enviar', async () => {
  const target = doc(user('otro'), 'opportunities', 'oferta', 'applications', 'otro');
  const base = application('otro');
  await assertFails(setDoc(target, { ...base, candidacy: { ...candidacySnapshot(), reviewed: false } }));
  const changed = candidacySnapshot(); changed.reviewedConditions.pay = 'S/ 100 por jornada';
  await assertFails(setDoc(target, { ...base, candidacy: changed }));
  await assertSucceeds(setDoc(target, { ...base, candidacy: candidacySnapshot() }));
  await assertFails(updateDoc(target, { 'candidacy.presentation': 'Otro texto' }));
});

test('CV solicitado requiere adjunto existente y una oferta antigua lo mantiene opcional', async () => {
  const owner = user('cliente'); const candidate = user('otro');
  await assertSucceeds(setDoc(doc(owner, 'opportunities', 'requiere-cv'), { ...opportunity('cliente'), cvRequired: true }));
  const target = doc(candidate, 'opportunities', 'requiere-cv', 'applications', 'otro');
  await assertFails(setDoc(target, application('otro')));
  await assertFails(setDoc(target, { ...application('otro'), cvAttached: true }));
  const batch = writeBatch(candidate);
  batch.set(target, { ...application('otro'), cvAttached: true });
  batch.set(doc(candidate, 'opportunities', 'requiere-cv', 'applications', 'otro', 'privateFiles', 'cv'), { data: Bytes.fromUint8Array(new TextEncoder().encode('%PDF-cv')), contentType: 'application/pdf', updatedAt: serverTimestamp() });
  await assertSucceeds(batch.commit());
});

test('solo la empresa registra la primera vista y puede pasar a entrevista sin alterar la candidatura', async () => {
  const candidate = user('candidato'); const owner = user('cliente');
  const path = ['opportunities', 'oferta', 'applications', 'candidato'];
  await assertSucceeds(setDoc(doc(candidate, ...path), application('candidato')));
  await assertFails(updateDoc(doc(candidate, ...path), { viewedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(owner, ...path), { viewedAt: serverTimestamp() }));
  await assertFails(updateDoc(doc(owner, ...path), { viewedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(owner, ...path), { status: 'interview', interviewAt: serverTimestamp() }));
  await assertSucceeds(getDoc(doc(candidate, ...path)));
  await assertSucceeds(updateDoc(doc(candidate, ...path), { status: 'withdrawn', withdrawnAt: serverTimestamp() }));
});

test('agenda privada: proponer, aceptar y pedir otro horario sin acceso de terceros', async () => {
  const owner = user('cliente'); const candidate = user('candidato');
  const app = ['opportunities', 'oferta', 'applications', 'candidato'];
  await assertSucceeds(setDoc(doc(candidate, ...app), application('candidato')));
  const id = '12345678-1234-1234-1234-123456789012';
  const proposal = { schemaVersion: 1, proposerId: 'cliente', startsAt: Timestamp.fromMillis(Date.now() + 86400000), durationMinutes: 30, mode: 'Presencial', place: 'Oficina acordada', meetingUrl: '', status: 'proposed', responseNote: '', createdAt: serverTimestamp(), updatedAt: serverTimestamp() };
  const batch = writeBatch(owner);
  batch.update(doc(owner, ...app), { status: 'interview', interviewAt: serverTimestamp(), currentInterviewId: id });
  batch.set(doc(owner, ...app, 'interviews', id), proposal);
  batch.set(doc(owner, ...app, 'messages', 'interview-' + id), { senderId: 'cliente', text: 'Propuesta de entrevista', createdAt: serverTimestamp() });
  await assertSucceeds(batch.commit());
  await assertFails(getDoc(doc(user('otro'), ...app, 'interviews', id)));
  await assertSucceeds(updateDoc(doc(candidate, ...app, 'interviews', id), { status: 'accepted', responseBy: 'candidato', responseNote: '', respondedAt: serverTimestamp(), updatedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(candidate, ...app, 'interviews', id), { status: 'reschedule', responseBy: 'candidato', responseNote: 'Disponible por la tarde', respondedAt: serverTimestamp(), updatedAt: serverTimestamp() }));
  await assertFails(updateDoc(doc(owner, ...app, 'interviews', id), { startsAt: Timestamp.fromMillis(Date.now() + 172800000), updatedAt: serverTimestamp() }));
});

test('pipeline mantiene separadas revisión y preselección y el postulante no cambia su etapa', async () => {
  const owner = user('cliente'); const candidate = user('candidato');
  const path = ['opportunities', 'oferta', 'applications', 'candidato'];
  await assertSucceeds(setDoc(doc(candidate, ...path), application('candidato')));
  await assertFails(updateDoc(doc(candidate, ...path), { status: 'shortlisted', shortlistedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(owner, ...path), { status: 'shortlisted', shortlistedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(owner, ...path), { status: 'reviewing', reviewedAt: serverTimestamp() }));
  await assertFails(updateDoc(doc(owner, ...path), { status: 'completed', completedAt: serverTimestamp() }));
});

test('las notas de candidatos solo pertenecen al dueño de la oportunidad', async () => {
  const owner = user('cliente'); const candidate = user('candidato'); const other = user('otro');
  const app = ['opportunities', 'oferta', 'applications', 'candidato'];
  await assertSucceeds(setDoc(doc(candidate, ...app), application('candidato')));
  const path = [...app, 'notes', 'current'];
  const note = { schemaVersion: 1, ownerId: 'cliente', text: 'Revisar proyecto compartido', createdAt: serverTimestamp(), updatedAt: serverTimestamp() };
  await assertSucceeds(setDoc(doc(owner, ...path), note));
  await assertSucceeds(getDoc(doc(owner, ...path)));
  await assertFails(getDoc(doc(candidate, ...path)));
  await assertFails(getDoc(doc(other, ...path)));
  await assertFails(setDoc(doc(candidate, ...path), { ...note, ownerId: 'candidato' }));
  await assertFails(getDocs(collection(owner, ...app, 'notes')));
});

test('tokens de dispositivos son privados y solo el dueño modifica preferencias válidas', async () => {
  const id = 'a'.repeat(64); const path = ['users', 'candidato', 'devices', id];
  const data = { schemaVersion: 1, token: 'token-de-dispositivo-de-prueba', enabled: true, messages: true, statuses: false, platform: 'android', updatedAt: serverTimestamp() };
  await assertSucceeds(setDoc(doc(user('candidato'), ...path), data));
  await assertFails(getDoc(doc(user('otro'), ...path)));
  await assertFails(setDoc(doc(user('otro'), ...path), data));
  await assertFails(setDoc(doc(user('candidato'), ...path), { ...data, enabled: 'sí' }));
});

test('notification history is private and clients can only acknowledge server events', async () => {
  await env.withSecurityRulesDisabled(async context => {
    await setDoc(doc(context.firestore(), 'users/trabajador/notifications/evento'), {title:'Mensaje',body:'Abre la app',read:false,createdAt:Timestamp.now()});
  });
  const mine=doc(user('trabajador'),'users/trabajador/notifications/evento');
  await assertSucceeds(getDoc(mine));
  await assertFails(getDoc(doc(user('tercero'),'users/trabajador/notifications/evento')));
  await assertSucceeds(updateDoc(mine,{read:true}));
  await assertFails(updateDoc(mine,{title:'Texto cambiado'}));
  await assertFails(setDoc(doc(user('trabajador'),'users/trabajador/notifications/falso'),{read:false}));
});

test('company reviews require a confirmed completed work and cannot be duplicated or edited', async () => {
  await env.withSecurityRulesDisabled(async context => {
    const db=context.firestore(); await setDoc(doc(db,'opportunities/trabajo'), {...opportunity('cliente'),createdAt:Timestamp.now(),updatedAt:Timestamp.now()});
    await setDoc(doc(db,'opportunities/trabajo/applications/trabajador'), {...application('trabajador'),status:'completed',workerConfirmedAt:Timestamp.now(),createdAt:Timestamp.now()});
  });
  const review={authorId:'trabajador',opportunityId:'trabajo',overall:4,communication:5,conditions:4,respect:5,createdAt:serverTimestamp()};
  const ref=doc(user('trabajador'),'companies/cliente/reviews/trabajo_trabajador');
  await assertSucceeds(setDoc(ref,review));
  await assertFails(updateDoc(ref,{overall:1}));
  await assertFails(setDoc(doc(user('tercero'),'companies/cliente/reviews/trabajo_tercero'),{...review,authorId:'tercero'}));
  await assertFails(setDoc(doc(user('cliente'),'companies/cliente/reviews/trabajo_cliente'),{...review,authorId:'cliente'}));
});

test('company following is private and cannot be written by another account', async () => {
  await env.withSecurityRulesDisabled(async context => { await setDoc(doc(context.firestore(),'users/cliente'),profile('cliente')); });
  const ref=doc(user('trabajador'),'users/trabajador/following/cliente');
  await assertSucceeds(setDoc(ref,{companyId:'cliente',name:'Empresa',createdAt:serverTimestamp()}));
  await assertFails(getDoc(doc(user('tercero'),'users/trabajador/following/cliente')));
  await assertFails(setDoc(doc(user('tercero'),'users/trabajador/following/otra'),{companyId:'otra',name:'Otra',createdAt:serverTimestamp()}));
  await assertSucceeds(deleteDoc(ref));
});

test('urgent flag must be boolean and can only be changed by the publisher', async () => {
  await env.withSecurityRulesDisabled(async context => { await setDoc(doc(context.firestore(),'opportunities/urgente'),{...opportunity('cliente'),createdAt:Timestamp.now(),updatedAt:Timestamp.now()}); });
  await assertFails(updateDoc(doc(user('trabajador'),'opportunities/urgente'),{urgent:true,updatedAt:serverTimestamp()}));
  await assertFails(updateDoc(doc(user('cliente'),'opportunities/urgente'),{urgent:'yes',updatedAt:serverTimestamp()}));
});

test('CUL remains owner private and rejects oversized or invalid uploads', async () => {
  const ref=doc(user('trabajador'),'users/trabajador/privateDocuments/cul');
  const data={provider:'firestore',storagePath:'',fileName:'CUL.pdf',size:5,contentType:'application/pdf',status:'ready',uploadedAt:serverTimestamp(),data:Bytes.fromUint8Array(new TextEncoder().encode('%PDF-'))};
  await assertSucceeds(setDoc(ref,data));
  await assertFails(getDoc(doc(user('cliente'),'users/trabajador/privateDocuments/cul')));
  await assertFails(updateDoc(ref,{status:'verified'}));
  await assertSucceeds(deleteDoc(ref));
  await assertFails(setDoc(ref,{...data,size:700001}));
  await assertFails(setDoc(ref,{...data,contentType:'image/png'}));
});

test('inclusive declaration cannot be changed by an applicant or stored with a non boolean value', async () => {
  await env.withSecurityRulesDisabled(async context => { await setDoc(doc(context.firestore(),'opportunities/inclusiva'),{...opportunity('cliente'),createdAt:Timestamp.now(),updatedAt:Timestamp.now()}); });
  await assertFails(updateDoc(doc(user('trabajador'),'opportunities/inclusiva'),{inclusive:true,updatedAt:serverTimestamp()}));
  await assertFails(updateDoc(doc(user('cliente'),'opportunities/inclusiva'),{inclusive:'certificada',updatedAt:serverTimestamp()}));
});
