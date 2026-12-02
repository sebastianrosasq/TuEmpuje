-- Optional private portraits for the existing Firebase-authenticated pilot.
-- Run after Third-Party Auth setup. Uses no public URL and no Android secret.
begin;
insert into storage.buckets(id, name, public, file_size_limit, allowed_mime_types)
values ('profile-photos', 'profile-photos', false, 500000, array['image/jpeg'])
on conflict(id) do update set public = false, file_size_limit = 500000, allowed_mime_types = array['image/jpeg'];
drop policy if exists "profile photo owner upload" on storage.objects;
create policy "profile photo owner upload" on storage.objects for insert to authenticated
with check (bucket_id = 'profile-photos' and auth.jwt()->>'cvStorageEnabled' = 'true'
  and (storage.foldername(name))[1] = auth.jwt()->>'sub');
drop policy if exists "profile photo owner read" on storage.objects;
create policy "profile photo owner read" on storage.objects for select to authenticated
using (bucket_id = 'profile-photos' and auth.jwt()->>'cvStorageEnabled' = 'true'
  and (storage.foldername(name))[1] = auth.jwt()->>'sub');
drop policy if exists "profile photo owner delete" on storage.objects;
create policy "profile photo owner delete" on storage.objects for delete to authenticated
using (bucket_id = 'profile-photos' and auth.jwt()->>'cvStorageEnabled' = 'true'
  and (storage.foldername(name))[1] = auth.jwt()->>'sub');
commit;
