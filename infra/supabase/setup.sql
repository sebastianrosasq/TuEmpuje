-- Piloto privado de CV con Firebase Auth como proveedor de identidad.
-- Ejecutar una vez en SQL Editor tras configurar Firebase Auth como Third-Party Auth.
-- No crea URLs públicas ni utiliza claves de servicio en Android.
begin;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('application-cvs', 'application-cvs', false, 5000000, array['application/pdf'])
on conflict (id) do update set public = false, file_size_limit = 5000000, allowed_mime_types = array['application/pdf'];

create table if not exists public.cv_shares (
  object_path text primary key,
  owner_uid text not null,
  recipient_uid text not null,
  opportunity_id text not null,
  created_at timestamptz not null default now(),
  check (object_path like owner_uid || '/%.pdf')
);
alter table public.cv_shares enable row level security;
revoke all on public.cv_shares from anon;
grant select, insert, delete on public.cv_shares to authenticated;
create index if not exists cv_shares_recipient_idx on public.cv_shares (recipient_uid, object_path);
create index if not exists cv_shares_opportunity_idx on public.cv_shares (opportunity_id);

drop policy if exists "cv share owner insert" on public.cv_shares;
create policy "cv share owner insert" on public.cv_shares for insert to authenticated
  with check ((auth.jwt()->>'cvStorageEnabled') = 'true' and owner_uid = auth.jwt()->>'sub' and object_path like owner_uid || '/%.pdf');
drop policy if exists "cv share participants read" on public.cv_shares;
create policy "cv share participants read" on public.cv_shares for select to authenticated
  using ((auth.jwt()->>'cvStorageEnabled') = 'true' and (owner_uid = auth.jwt()->>'sub' or recipient_uid = auth.jwt()->>'sub'));
drop policy if exists "cv share owner delete" on public.cv_shares;
create policy "cv share owner delete" on public.cv_shares for delete to authenticated
  using ((auth.jwt()->>'cvStorageEnabled') = 'true' and owner_uid = auth.jwt()->>'sub');

drop policy if exists "cv owner uploads" on storage.objects;
create policy "cv owner uploads" on storage.objects for insert to authenticated
  with check (bucket_id = 'application-cvs' and (auth.jwt()->>'cvStorageEnabled') = 'true' and (storage.foldername(name))[1] = auth.jwt()->>'sub');
drop policy if exists "cv owner or recipient reads" on storage.objects;
create policy "cv owner or recipient reads" on storage.objects for select to authenticated
  using (bucket_id = 'application-cvs' and (auth.jwt()->>'cvStorageEnabled') = 'true' and (
    (storage.foldername(name))[1] = auth.jwt()->>'sub'
    or exists (select 1 from public.cv_shares s where s.object_path = name and s.recipient_uid = auth.jwt()->>'sub')
  ));
drop policy if exists "cv owner deletes" on storage.objects;
create policy "cv owner deletes" on storage.objects for delete to authenticated
  using (bucket_id = 'application-cvs' and (auth.jwt()->>'cvStorageEnabled') = 'true' and (storage.foldername(name))[1] = auth.jwt()->>'sub');
commit;
