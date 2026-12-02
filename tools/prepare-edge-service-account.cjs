// Local administrative setup. Preview by default; secrets are written only to an ignored file.
const fs = require('node:fs');
const path = require('node:path');
const { spawnSync } = require('node:child_process');
const { GoogleAuth } = require('../infra/functions/node_modules/google-auth-library');

const project = 'tuempuje-dev-e1835b';
const root = path.resolve(__dirname, '..');
const output = path.join(root, 'infra', 'supabase', '.env.edge.local');
const roleId = 'tuempujeEdgePilot';
const accountId = 'tuempuje-edge-pilot';
const email = `${accountId}@${project}.iam.gserviceaccount.com`;
const roleName = `projects/${project}/roles/${roleId}`;
const permissions = ['datastore.databases.get', 'datastore.entities.get', 'datastore.entities.list', 'datastore.entities.create',
  'datastore.entities.update', 'datastore.entities.delete', 'firebaseauth.users.get', 'firebaseauth.users.delete', 'cloudmessaging.messages.create'];

async function main() {
  if (!process.argv.includes('--apply')) {
    console.log(JSON.stringify({ mode: 'preview', project, serviceAccount: email, role: roleName, permissions, secretFileIgnored: spawnSync('git', ['check-ignore', '--quiet', output], { cwd: root }).status === 0,
      actions: ['Create or reuse a dedicated service account and narrowly scoped custom role', 'Preserve the current IAM policy and add only this binding', 'Create one key only when the ignored secret file is absent'], billingChanges: false }, null, 2));
    return;
  }
  if (spawnSync('git', ['check-ignore', '--quiet', output], { cwd: root }).status !== 0) throw new Error('Secret destination is not ignored by Git');
  if (fs.existsSync(output)) { console.log('The ignored secret file already exists. No additional key was created.'); return; }
  const auth = new GoogleAuth({ scopes: ['https://www.googleapis.com/auth/cloud-platform'] });
  const client = await auth.getClient();
  async function request(url, method = 'GET', data) { return (await client.request({ url, method, data, timeout: 20000 })).data; }
  const iam = `https://iam.googleapis.com/v1/projects/${project}`;
  let account;
  try { account = await request(`${iam}/serviceAccounts/${email}`); }
  catch (error) { if (error.response?.status !== 404) throw error; account = await request(`${iam}/serviceAccounts`, 'POST', { accountId, serviceAccount: { displayName: 'TuEmpuje pilot Edge Functions' } }); }
  let role;
  try { role = await request(`https://iam.googleapis.com/v1/${roleName}`); }
  catch (error) { if (error.response?.status !== 404) throw error; }
  if (role && role.description !== 'Managed by TuEmpuje pilot server setup') throw new Error('Existing role is not managed by this setup');
  const definition = { title: 'TuEmpuje Edge pilot', description: 'Managed by TuEmpuje pilot server setup', includedPermissions: permissions, stage: 'GA' };
  if (!role) await request(`${iam}/roles`, 'POST', { roleId, role: definition });
  else if (permissions.some(value => !role.includedPermissions.includes(value)) || role.includedPermissions.some(value => !permissions.includes(value)))
    await request(`https://iam.googleapis.com/v1/${roleName}?updateMask=includedPermissions`, 'PATCH', { ...role, includedPermissions: permissions });
  const policyUrl = `https://cloudresourcemanager.googleapis.com/v1/projects/${project}`;
  const policy = await request(`${policyUrl}:getIamPolicy`, 'POST', { options: { requestedPolicyVersion: 3 } });
  const member = `serviceAccount:${email}`;
  const existing = policy.bindings?.find(binding => binding.role === roleName && !binding.condition);
  if (!existing?.members?.includes(member)) {
    if (existing) existing.members.push(member);
    else policy.bindings = [...(policy.bindings || []), { role: roleName, members: [member] }];
    await request(`${policyUrl}:setIamPolicy`, 'POST', { policy });
  }
  // The key is never printed, passed on a command line, or stored in Android.
  const key = await request(`${iam}/serviceAccounts/${account.email}/keys`, 'POST', { privateKeyType: 'TYPE_GOOGLE_CREDENTIALS_FILE' });
  const credentials = JSON.parse(Buffer.from(key.privateKeyData, 'base64').toString('utf8'));
  fs.writeFileSync(output, `FIREBASE_PROJECT_ID=${project}\nFIREBASE_SERVICE_ACCOUNT_JSON=${JSON.stringify(credentials)}\n`, { mode: 0o600, flag: 'wx' });
  console.log('Dedicated identity prepared. Secrets saved only to the ignored server configuration file. No billing configuration was changed.');
}
main().catch(error => { console.error(`Server identity setup did not complete (${error.response?.status || error.code || 'configuration'}). No credentials were printed.`); process.exitCode = 1; });
