/*
 * Restablece SOLO los datos compartidos del MVP de demostración.
 * Conserva las cuentas existentes para no bloquear el acceso de desarrollo y crea
 * cuentas deterministas de demostración. Requiere --confirm y credenciales ADC.
 */
const path = require('node:path');
const admin = require('node:module').createRequire(path.join(__dirname, '..', 'functions', 'index.js'));
const { initializeApp, applicationDefault } = admin('firebase-admin/app');
const { getAuth } = admin('firebase-admin/auth');
const { getFirestore, FieldValue, Timestamp } = admin('firebase-admin/firestore');

const PROJECT_ID = 'tuempuje-dev-e1835b';
const confirmed = process.argv.includes('--confirm');
const dryRun = process.argv.includes('--dry-run');
const purgeLegacyProfiles = process.argv.includes('--purge-legacy-profiles');
if (!confirmed && !dryRun) throw new Error('Ejecuta con --dry-run para revisar o con --confirm para restablecer el MVP.');

initializeApp({ credential: applicationDefault(), projectId: PROJECT_ID });
const db = getFirestore();
const auth = getAuth();

const accounts = [
  { uid: 'demo-lumbre', email: 'demo.lumbre@tuempuje.test', name: 'Estudio Lumbre', type: 'company', district: 'Cercado, Arequipa', sector: 'Producción audiovisual', description: 'Estudio local dedicado a fotografía de producto y contenido digital.' },
  { uid: 'demo-casaolivo', email: 'demo.casaolivo@tuempuje.test', name: 'Casa Olivo', type: 'company', district: 'Yanahuara, Arequipa', sector: 'Comercio minorista', description: 'Tienda local de productos para el hogar y regalos.' },
  { uid: 'demo-puntoencuentro', email: 'demo.puntoencuentro@tuempuje.test', name: 'Punto Encuentro', type: 'company', district: 'Cayma, Arequipa', sector: 'Eventos y experiencias', description: 'Equipo que organiza actividades culturales y experiencias para comunidades locales.' },
  { uid: 'demo-roca', email: 'demo.roca@tuempuje.test', name: 'Taller Roca Digital', type: 'company', district: 'Arequipa', sector: 'Servicios digitales', description: 'Pequeño equipo que construye y mantiene productos digitales.' },
  { uid: 'demo-valeria', email: 'demo.valeria@tuempuje.test', name: 'Valeria Torres', type: 'person', district: 'Cercado, Arequipa', skills: 'Fotografía básica, organización de materiales y Canva', experience: 'Apoyé en proyectos universitarios de fotografía y contenido digital.', availability: 'Sábados y domingos', education: 'Estudiante de Comunicación' },
  { uid: 'demo-mateo', email: 'demo.mateo@tuempuje.test', name: 'Mateo Flores', type: 'person', district: 'Paucarpata, Arequipa', skills: 'Edición de video vertical, subtítulos y CapCut', experience: 'He editado videos cortos para emprendimientos y proyectos de estudio.', availability: 'Tardes y fines de semana', education: 'Estudiante de Diseño y Desarrollo de Software' },
  { uid: 'demo-camila', email: 'demo.camila@tuempuje.test', name: 'Camila Paredes', type: 'person', district: 'Cayma, Arequipa', skills: 'Organización de eventos, atención al público y trabajo en equipo', experience: 'Participé como voluntaria en actividades culturales y ferias estudiantiles.', availability: 'Mañanas y fines de semana', education: 'Estudiante de Administración' },
  { uid: 'demo-daniela', email: 'demo.daniela@tuempuje.test', name: 'Daniela Rivas', type: 'person', district: 'José Luis Bustamante y Rivero, Arequipa', skills: 'Excel básico, atención al cliente y redacción', experience: 'Experiencia académica organizando información y coordinando grupos.', availability: 'Lunes a sábado por las tardes', education: 'Estudiante de Administración de Negocios' },
];

const opportunities = [
  { id: 'foto-catalogo', ownerId: 'demo-lumbre', title: 'Asistente de fotografía para catálogo', category: 'Creativo', location: 'Cercado, cerca de la Plaza de Armas, Arequipa', pay: 'S/ 90.00 · Por día', duration: 'Sábado · 9:00 a. m. a 3:00 p. m.', workMode: 'Presencial', noExperienceRequired: true, vacancies: 2, description: 'Apoya en la preparación de productos, fondos y materiales para una sesión de fotografía de catálogo. El estudio brinda el equipo y una inducción breve antes de iniciar.', requirements: 'Puntualidad, cuidado de materiales y disposición para seguir indicaciones.' },
  { id: 'edicion-reels', ownerId: 'demo-lumbre', title: 'Edición de videos cortos para redes', category: 'Diseño y edición', location: 'Remoto · Arequipa', pay: 'S/ 120.00 · Por tarea', duration: 'Entrega coordinada · hasta 3 días', workMode: 'Remoto', noExperienceRequired: true, vacancies: 1, description: 'Edita dos videos verticales con material entregado por el equipo, incorpora subtítulos y entrega versiones listas para publicar en redes sociales.', requirements: 'Manejo básico de CapCut, Premiere o herramienta equivalente; atención a las indicaciones.' },
  { id: 'atencion-tienda', ownerId: 'demo-casaolivo', title: 'Apoyo en atención de tienda', category: 'Ventas y atención', location: 'Yanahuara, cerca de la plaza principal, Arequipa', pay: 'S/ 75.00 · Por día', duration: 'Viernes · 10:00 a. m. a 5:00 p. m.', workMode: 'Presencial', noExperienceRequired: true, vacancies: 1, description: 'Orienta a clientes, ordena productos y apoya a la encargada con el registro básico de ventas durante una jornada de alta afluencia.', requirements: 'Trato cordial, responsabilidad y disponibilidad durante todo el horario.' },
  { id: 'jornada-evento', ownerId: 'demo-puntoencuentro', title: 'Asistencia para una jornada de eventos', category: 'Eventos', location: 'Cayma, cerca de la plaza principal, Arequipa', pay: 'S/ 85.00 · Por día', duration: 'Domingo · 8:00 a. m. a 3:00 p. m.', workMode: 'Presencial', noExperienceRequired: true, vacancies: 2, description: 'Prepara materiales, orienta a asistentes y acompaña la organización del espacio durante una actividad cultural de una jornada.', requirements: 'Comunicación clara, puntualidad y disposición para trabajar en equipo.' },
  { id: 'inventario-tienda', ownerId: 'demo-casaolivo', title: 'Apoyo en inventario y organización', category: 'Logística', location: 'Cerro Colorado, Arequipa', pay: 'S/ 80.00 · Por día', duration: 'Martes · 9:00 a. m. a 4:00 p. m.', workMode: 'Presencial', noExperienceRequired: true, vacancies: 1, description: 'Cuenta productos, los ordena por categoría y registra cantidades en una hoja compartida con acompañamiento de la persona responsable.', requirements: 'Orden, atención al detalle y manejo básico de hojas de cálculo.' },
  { id: 'web-informativa', ownerId: 'demo-roca', title: 'Actualización de una página informativa', category: 'Programación', location: 'Remoto · Arequipa', pay: 'S/ 180.00 · Por tarea', duration: 'Entrega coordinada · hasta 5 días', workMode: 'Remoto', noExperienceRequired: false, vacancies: 1, description: 'Actualiza textos, imágenes y enlaces de una página existente. El equipo entrega los materiales, revisa avances y publica el resultado.', requirements: 'Conocimientos básicos de HTML y CSS; capacidad para comunicar avances.' },
  { id: 'taller-digital', ownerId: 'demo-puntoencuentro', title: 'Apoyo en taller de herramientas digitales', category: 'Educación', location: 'José Luis Bustamante y Rivero, Arequipa', pay: 'S/ 40.00 · Por hora', duration: 'Dos sesiones de 1 hora · por coordinar', workMode: 'Presencial', noExperienceRequired: true, vacancies: 1, description: 'Acompaña ejercicios sencillos de documentos y videollamadas para personas adultas durante un taller guiado.', requirements: 'Paciencia, comunicación clara y manejo de herramientas ofimáticas.' },
  { id: 'pedidos-emprendimiento', ownerId: 'demo-daniela', title: 'Apoyo para organizar pedidos de un emprendimiento', category: 'Ayudantía', location: 'Paucarpata, Arequipa', pay: 'S/ 70.00 · Por día', duration: 'Miércoles · 1:00 p. m. a 6:00 p. m.', workMode: 'Presencial', noExperienceRequired: true, vacancies: 1, description: 'Revisa una lista, empaqueta productos y prepara pedidos junto a la persona responsable. La actividad no incluye reparto.', requirements: 'Orden, puntualidad y cuidado de los productos.' },
];

const threads = [
  { job: 'foto-catalogo', worker: 'demo-valeria', status: 'reviewing', messages: [['demo-valeria', 'Hola, me interesa apoyar en la sesión. He organizado materiales para proyectos de fotografía en mis estudios.'], ['demo-lumbre', 'Gracias, Valeria. La sesión será el sábado de 9 a 3 y el equipo estará a cargo del fotógrafo.'], ['demo-valeria', 'Perfecto, tengo disponibilidad en ese horario. ¿Debo llevar algo?'], ['demo-lumbre', 'No es necesario. Nosotros proporcionamos los materiales y te avisaremos al finalizar la revisión.']] },
  { job: 'edicion-reels', worker: 'demo-mateo', status: 'selected', messages: [['demo-mateo', 'Puedo apoyar con la edición de los dos videos. Trabajo con formatos verticales y subtítulos.'], ['demo-lumbre', 'Ya revisamos tu perfil. ¿Podrías entregar una primera versión en dos días?'], ['demo-mateo', 'Sí, puedo enviar una primera versión en ese plazo para revisar ritmo y textos.'], ['demo-lumbre', 'Perfecto. Coordinemos el material y las indicaciones antes de comenzar.']] },
  { job: 'jornada-evento', worker: 'demo-camila', status: 'completed', messages: [['demo-camila', 'Gracias por contar conmigo para apoyar en la jornada. Confirmo mi disponibilidad desde las ocho.'], ['demo-puntoencuentro', 'Al llegar te presentaremos al equipo y revisaremos juntos la organización del espacio.'], ['demo-puntoencuentro', 'Muchas gracias por tu apoyo hoy. Ya marcamos el trabajo como finalizado.'], ['demo-camila', 'Gracias a ustedes. Confirmaré la experiencia en mi bitácora.']] },
  { job: 'atencion-tienda', worker: 'demo-daniela', status: 'pending', messages: [['demo-daniela', 'Hola, tengo disponibilidad el viernes y experiencia académica atendiendo actividades con público.'], ['demo-casaolivo', 'Gracias, Daniela. Revisaremos tu postulación durante la tarde y te escribiremos por aquí.']] },
];

const volatileCollections = ['opportunities', 'reports', 'conversationReports', 'workReferences', 'referenceDisputes', 'moderationActions', 'deletionJobs', 'deletionRequests'];

async function deleteCollection(name) {
  const snapshot = await db.collection(name).get();
  for (const document of snapshot.docs) await db.recursiveDelete(document.ref);
  return snapshot.size;
}

async function ensureAccount(item) {
  try { await auth.getUser(item.uid); }
  catch (error) {
    if (error.code !== 'auth/user-not-found') throw error;
    await auth.createUser({ uid: item.uid, email: item.email, password: 'DemoTuEmpuje2026!', displayName: item.name });
  }
  const isCompany = item.type === 'company';
  await db.collection('users').doc(item.uid).set({
    uid: item.uid, email: item.email, displayName: item.name, dni: '00000000', documentType: 'DNI', phone: '900000000', nationality: 'Peruana',
    role: isCompany ? 'employer' : 'worker', accountType: isCompany ? 'company' : 'person', interests: isCompany ? [] : ['Creativo', 'Ayudantía', 'Diseño y edición'],
    district: item.district, skills: item.skills || 'Organización, comunicación y herramientas digitales', experience: item.experience || 'Experiencia coordinando tareas y proyectos locales.',
    availability: item.availability || 'Lunes a sábado por coordinar', education: item.education || 'Información de empresa', portfolio: '',
    ...(isCompany ? { organization: item.name, businessType: 'NEGOCIO', businessSector: item.sector, businessDescription: item.description } : { businessType: 'PERSONA' }),
  }, { merge: true });
}

async function main() {
  const inventory = {};
  for (const name of volatileCollections) inventory[name] = (await db.collection(name).count().get()).data().count;
  const demoIds = new Set(accounts.map(item => item.uid));
  const users = await db.collection('users').get();
  const legacyProfiles = users.docs.filter(item => !demoIds.has(item.id));
  console.log('Inventario que se reemplazará:', inventory);
  console.log(`Perfiles heredados: ${legacyProfiles.length}${purgeLegacyProfiles ? ' (se retirarán)' : ' (se conservarán)'}`);
  if (dryRun) return;

  for (const name of volatileCollections) await deleteCollection(name);
  if (purgeLegacyProfiles) for (const profile of legacyProfiles) await db.recursiveDelete(profile.ref);
  for (const account of accounts) await ensureAccount(account);
  const byId = new Map(accounts.map(item => [item.uid, item]));
  const now = Date.now();
  for (const [index, item] of opportunities.entries()) {
    const owner = byId.get(item.ownerId);
    const selectedCount = threads.filter(thread => thread.job === item.id && ['selected', 'completed'].includes(thread.status)).length;
    await db.collection('opportunities').doc(item.id).set({
      ownerId: item.ownerId, ownerName: owner.name, title: item.title, category: item.category, location: item.location, pay: item.pay,
      duration: item.duration, description: item.description, requirements: item.requirements, vacancies: item.vacancies, selectedCount,
      status: 'published', workMode: item.workMode, noExperienceRequired: item.noExperienceRequired, createdAt: Timestamp.fromMillis(now - index * 3_600_000),
      ...(owner.type === 'company' ? { publicBusinessName: owner.name, publicBusinessSector: owner.sector, publicBusinessDescription: owner.description } : {}),
    });
  }
  for (const thread of threads) {
    const worker = byId.get(thread.worker);
    const appRef = db.collection('opportunities').doc(thread.job).collection('applications').doc(thread.worker);
    await appRef.set({ applicantId: thread.worker, applicantName: worker.name, applicantSkills: worker.skills, applicantExperience: worker.experience,
      applicantAvailability: worker.availability, applicantDistrict: worker.district, applicantEducation: worker.education, applicantPortfolio: '', status: thread.status,
      createdAt: Timestamp.fromMillis(now - 86_400_000), ...(thread.status !== 'pending' ? { reviewedAt: Timestamp.fromMillis(now - 43_200_000) } : {}),
      ...(['selected', 'completed'].includes(thread.status) ? { selectedAt: Timestamp.fromMillis(now - 21_600_000) } : {}),
      ...(thread.status === 'completed' ? { completedAt: Timestamp.fromMillis(now - 3_600_000), workerConfirmedAt: Timestamp.fromMillis(now - 1_800_000) } : {}),
    });
    for (const [index, [senderId, text]] of thread.messages.entries()) {
      await appRef.collection('messages').doc(`mensaje-${index + 1}`).set({ senderId, text, createdAt: Timestamp.fromMillis(now - (thread.messages.length - index) * 900_000) });
    }
  }
  const jobs = await db.collection('opportunities').get();
  let applications = 0; let messages = 0;
  for (const job of jobs.docs) {
    const rows = await job.ref.collection('applications').get(); applications += rows.size;
    for (const row of rows.docs) messages += (await row.ref.collection('messages').count().get()).data().count;
  }
  if (jobs.size !== opportunities.length || applications !== threads.length || messages !== threads.reduce((sum, item) => sum + item.messages.length, 0)) {
    throw new Error('La validación del inventario no coincide; revisa la carga antes de usarla.');
  }
  console.log(`MVP preparado: ${jobs.size} oportunidades, ${applications} postulaciones y ${messages} mensajes.`);
  console.log('Cuentas demo: demo.lumbre@tuempuje.test y demo.valeria@tuempuje.test · contraseña: DemoTuEmpuje2026!');
}

main().then(() => process.exit(0)).catch(error => { console.error(error.stack || error.message); process.exit(1); });
