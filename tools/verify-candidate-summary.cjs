// Read-only readiness check for the private candidate summary. Uses local administrator ADC.
// Never signs in as a publisher, sends candidate data, or prints account identifiers.
const { createRequire } = require('node:module');
const fromFunctions = createRequire(require.resolve('../infra/functions/package.json'));
const { initializeApp, applicationDefault, deleteApp } = fromFunctions('firebase-admin/app');
const { getFirestore } = fromFunctions('firebase-admin/firestore');

const active = new Set(['pending', 'reviewing', 'shortlisted', 'interview', 'selected']);

async function main() {
  const app = initializeApp({
    projectId: 'tuempuje-dev-e1835b',
    credential: applicationDefault(),
  }, 'candidate-summary-readiness');
  try {
    const jobs = await getFirestore(app).collection('opportunities').limit(80).get();
    let withCriteria = 0;
    let withCandidates = 0;
    let ready = 0;
    for (const job of jobs.docs) {
      const requirements = await job.ref.collection('requirements').limit(9).get();
      const criteria = requirements.docs.filter(row => row.get('confirmedByPublisher') === true);
      const validCriteria = criteria.length >= 1 && criteria.length <= 8;
      if (validCriteria) withCriteria++;
      const applications = await job.ref.collection('applications').limit(12).get();
      const hasCandidates = applications.docs.some(row =>
        row.id === row.get('applicantId') && active.has(row.get('status')));
      if (hasCandidates) withCandidates++;
      if (validCriteria && hasCandidates && job.get('ownerId')) ready++;
    }
    console.log(`Oportunidades revisadas: ${jobs.size}; con requisitos confirmados: ${withCriteria}; con candidaturas activas: ${withCandidates}; listas para el resumen: ${ready}`);
  } finally {
    await deleteApp(app);
  }
}

main().catch(error => {
  console.error('No se pudo verificar la preparación del resumen:', error.code || error.name || 'unknown');
  process.exitCode = 1;
});
