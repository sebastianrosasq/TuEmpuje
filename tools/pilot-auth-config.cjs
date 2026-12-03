// Administrative ADC only. Reads a redacted configuration; --enable-guest changes ONE flag.
const { GoogleAuth } = require('../infra/functions/node_modules/google-auth-library');
async function main() {
  const auth = new GoogleAuth({scopes:['https://www.googleapis.com/auth/cloud-platform']});
  const client = await auth.getClient();
  const url = 'https://identitytoolkit.googleapis.com/admin/v2/projects/tuempuje-dev-e1835b/config';
  if (process.argv.includes('--enable-guest')) await client.request({url,method:'PATCH',params:{updateMask:'signIn.anonymous.enabled'},data:{signIn:{anonymous:{enabled:true}}},timeout:20000});
  const {data} = await client.request({url,timeout:20000});
  console.log(JSON.stringify({anonymousEnabled:data.signIn?.anonymous?.enabled === true,emailPasswordEnabled:data.signIn?.email?.enabled === true,billingChanged:false}));
}
main().catch(error => {console.error('No se pudo comprobar la configuración administrativa:',error.response?.status || error.code || 'unknown');process.exitCode=1;});
