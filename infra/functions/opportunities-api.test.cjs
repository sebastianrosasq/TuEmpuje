const test = require('node:test');
const assert = require('node:assert/strict');
const { createOpportunitiesService } = require('./opportunities-api.cjs');

class Snapshot {
  constructor(ref, data) { this.ref = ref; this.id = ref.id; this.value = data; this.exists = Boolean(data); }
  data() { return this.value; }
  get(field) { return this.value?.[field]; }
}

class Query {
  constructor(db, path, filters = []) { this.db = db; this.path = path; this.filters = filters; }
  where(field, operator, value) { return new Query(this.db, this.path, [...this.filters, [field, operator, value]]); }
  async get() {
    const prefix = `${this.path}/`;
    const depth = this.path.split('/').length + 1;
    const docs = [...this.db.docs.entries()]
      .filter(([key, value]) => key.startsWith(prefix) && key.split('/').length === depth && value)
      .filter(([, value]) => this.filters.every(([field, operator, wanted]) => operator === '==' && value[field] === wanted))
      .map(([key, value]) => new Snapshot(new Ref(this.db, key), value));
    return { docs };
  }
}

class Collection extends Query {
  doc(id = `generated-${++this.db.sequence}`) { return new Ref(this.db, `${this.path}/${id}`); }
}

class Ref {
  constructor(db, path) { this.db = db; this.path = path; this.id = path.split('/').at(-1); }
  collection(name) { return new Collection(this.db, `${this.path}/${name}`); }
  async get() { return new Snapshot(this, this.db.docs.get(this.path)); }
  async set(value) { this.db.docs.set(this.path, { ...value }); }
  async update(value) { this.db.docs.set(this.path, { ...this.db.docs.get(this.path), ...value }); }
}

class FakeFirestore {
  constructor() { this.docs = new Map(); this.sequence = 0; }
  collection(name) { return new Collection(this, name); }
  batch() {
    const writes = [];
    return {
      set(ref, value) { writes.push(() => ref.set(value)); return this; },
      update(ref, value) { writes.push(() => ref.update(value)); return this; },
      async commit() { for (const write of writes) await write(); },
    };
  }
  async runTransaction(block) {
    return block({ get: ref => ref.get(), set: (ref, value) => ref.set(value), update: (ref, value) => ref.update(value) });
  }
}

test('la API aplica permisos y CRUD de oportunidades', async () => {
  const db = new FakeFirestore();
  await db.collection('users').doc('empresa').set({ accountType: 'company', displayName: 'Lima Norte Servicios', organization: 'Lima Norte Servicios', businessSector: 'Servicios', businessDescription: 'Apoyo operativo.' });
  await db.collection('publisherTrust').doc('empresa').set({ approved: true });
  await db.collection('users').doc('persona').set({ accountType: 'person', displayName: 'Ana Torres', skills: 'Atención al cliente', availability: 'Tardes' });
  const api = createOpportunitiesService(db);
  const input = { title: 'Apoyo en tienda', description: 'Apoyo temporal para ordenar productos y atender consultas.', location: 'Cayma, Arequipa', pay: 'S/ 70 por día', duration: '1 jornada', requirements: 'Responsabilidad y puntualidad', vacancies: 2, category: 'Ventas', workMode: 'Presencial', noExperienceRequired: true, includeBusiness: true };

  const created = await api.create('empresa', input);
  assert.equal(created.ownerId, 'empresa');
  assert.equal(created.publicBusinessName, 'Lima Norte Servicios');
  assert.equal(created.sourceType, 'direct');
  assert.equal(created.sourceLabel, 'TuEmpuje');
  assert.equal(created.applyMode, 'internal');
  assert.equal((await api.list('persona')).length, 1);

  const edited = await api.update('empresa', created.id, { ...input, title: 'Apoyo en tienda por campaña' });
  assert.equal(edited.title, 'Apoyo en tienda por campaña');
  await api.apply('persona', created.id);
  const application = await db.collection('opportunities').doc(created.id).collection('applications').doc('persona').get();
  assert.equal(application.get('status'), 'pending');
  assert.equal(application.get('cvAttached'), false);

  await api.remove('empresa', created.id);
  assert.equal((await db.collection('opportunities').doc(created.id).get()).get('status'), 'removed');
});
