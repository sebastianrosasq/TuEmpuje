const path = require('node:path');
const admin = require('node:module').createRequire(path.join(__dirname, '..', 'functions', 'index.js'));
const { initializeApp, applicationDefault } = admin('firebase-admin/app');
const { getAuth } = admin('firebase-admin/auth');

initializeApp({ credential: applicationDefault(), projectId: 'tuempuje-dev-e1835b' });

async function main() {
  let pageToken;
  do {
    const page = await getAuth().listUsers(1000, pageToken);
    for (const user of page.users) console.log(`${user.uid}\t${user.email || ''}\t${user.providerData.map(item => item.providerId).join(',')}`);
    pageToken = page.pageToken;
  } while (pageToken);
}
main().catch(error => { console.error(error.message); process.exitCode = 1; });
