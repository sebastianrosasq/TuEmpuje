// Datos ficticios para una presentación aislada. No apunta al proyecto de desarrollo.
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const admin = require('node:module').createRequire(path.join(__dirname, '..', 'functions', 'index.js'));
const { initializeApp, applicationDefault } = admin('firebase-admin/app');
const { getAuth } = admin('firebase-admin/auth');
const { getFirestore, Timestamp } = admin('firebase-admin/firestore');

const args = process.argv.slice(2);
const index = args.indexOf('--project');
const project = index >= 0 ? args[index + 1] : '';
const emulator = Boolean(process.env.FIRESTORE_EMULATOR_HOST && process.env.FIREBASE_AUTH_EMULATOR_HOST);
if (!((emulator && project === 'demo-tuempuje') || (!emulator && project === 'tuempuje-presentacion-26' && args.includes('--confirm')))) {
  throw new Error('Usa los emuladores con demo-tuempuje o el proyecto aislado tuempuje-presentacion-26 con --confirm');
}
initializeApp({ projectId: project, ...(emulator ? {} : { credential: applicationDefault() }) });
const db = getFirestore();
const jobs = require('./oportunidades.json');
const conversations = require('./conversaciones.json');
const credentialPath = path.join(__dirname, '..', '.env.presentacion.local');
async function createIfMissing(ref, value) {
  try { await ref.create(value); } catch (error) { if (error.code !== 6 && error.code !== 'already-exists') throw error; }
}

async function main() {
  let credentials;
  try { credentials = JSON.parse(fs.readFileSync(credentialPath, 'utf8')); }
  catch (error) {
    if (error.code !== 'ENOENT') throw error;
    credentials = { password: crypto.randomBytes(20).toString('base64url') };
    fs.writeFileSync(credentialPath, JSON.stringify(credentials, null, 2), { flag: 'wx', mode: 0o600 });
  }
  const accounts = new Map();
  async function account(uid, name, company) {
    const email = `${uid}@example.test`;
    try { const existing = await getAuth().getUser(uid); if (existing.email !== email) throw new Error('El identificador ya pertenece a otra cuenta'); }
    catch (error) {
      if (error.code !== 'auth/user-not-found') throw error;
      await getAuth().createUser({ uid, email, password: credentials.password, displayName: name });
    }
    const user = { uid, email, displayName: name, dni: '00000000', phone: '900000000', nationality: 'Peruana', role: company ? 'employer' : 'worker', accountType: company ? 'company' : 'person', interests: [], district: 'Arequipa', skills: 'Organización, comunicación y herramientas digitales', availability: 'Tardes y fines de semana', experience: 'Proyectos personales y actividades de formación', education: 'Estudios en curso', portfolio: '' };
    if (company) Object.assign(user, { organization: name, businessType: 'NEGOCIO', businessSector: 'Servicios', businessDescription: 'Equipo local de servicios y proyectos' });
    await createIfMissing(db.collection('users').doc(uid), user);
    accounts.set(uid, user);
    return user;
  }
  for (const [position, job] of jobs.entries()) {
    const uid = `demo-empleador-${job.id}`;
    const owner = await account(uid, job.empresa, job.tipo === 'company');
    const selectedCount = conversations.some(thread => thread.oportunidad === job.id && ['selected', 'completed'].includes(thread.estado)) ? 1 : 0;
    const details = { ownerId: uid, ownerName: owner.displayName, title: job.titulo, category: job.categoria, location: job.ubicacion, pay: job.pago, duration: job.horario, description: job.tareas, requirements: job.requisitos, vacancies: 2, selectedCount, status: 'published', workMode: job.modalidad, noExperienceRequired: job.sinExperiencia, createdAt: Timestamp.fromMillis(Date.now() - position * 3600000) };
    if (job.tipo === 'company') Object.assign(details, { publicBusinessName: job.empresa, publicBusinessSector: 'Servicios', publicBusinessDescription: 'Equipo local de servicios y proyectos' });
    await createIfMissing(db.collection('opportunities').doc(`demo-${job.id}`), details);
  }
  for (const [position, thread] of conversations.entries()) {
    const worker = await account(`demo-candidato-${position + 1}`, thread.candidato, false);
    const ref = db.collection('opportunities').doc(`demo-${thread.oportunidad}`).collection('applications').doc(worker.uid);
    await createIfMissing(ref, { applicantId: worker.uid, applicantName: worker.displayName, applicantSkills: worker.skills, applicantExperience: worker.experience, applicantAvailability: worker.availability, applicantDistrict: worker.district, applicantEducation: worker.education, applicantPortfolio: '', status: thread.estado, createdAt: Timestamp.fromMillis(Date.now() - 86400000), ...(['selected', 'completed'].includes(thread.estado) ? { selectedAt: Timestamp.fromMillis(Date.now() - 7200000) } : {}), ...(thread.estado === 'completed' ? { completedAt: Timestamp.fromMillis(Date.now() - 3600000) } : {}) });
    for (const [n, message] of thread.mensajes.entries()) {
      await createIfMissing(ref.collection('messages').doc(`mensaje-${n + 1}`), { senderId: message.autor === 'candidato' ? worker.uid : `demo-empleador-${thread.oportunidad}`, text: message.texto, createdAt: Timestamp.fromMillis(Date.now() - 3600000 + n * 60000) });
    }
  }
  console.log(`Preparadas ${jobs.length} oportunidades y ${conversations.length} conversaciones en el entorno aislado`);
  console.log('Las credenciales de demostración se guardaron localmente fuera de Git');
}
main().catch(error => { console.error(error.message); process.exitCode = 1; });
