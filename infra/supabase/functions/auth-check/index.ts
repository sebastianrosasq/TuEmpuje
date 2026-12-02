import { endpoint } from "../_shared/http.ts";

Deno.serve(endpoint(async session => ({ ok: true, uid: session.uid, emailVerified: session.verifiedEmail })));
