begin;
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values ('career-certificates','career-certificates',false,5000000,array['application/pdf'])
on conflict(id) do update set public=false,file_size_limit=5000000,allowed_mime_types=array['application/pdf'];
drop policy if exists "private career certificate upload" on storage.objects;
create policy "private career certificate upload" on storage.objects for insert to authenticated
with check (bucket_id='career-certificates' and auth.jwt()->>'cvStorageEnabled'='true' and (storage.foldername(name))[1]=auth.jwt()->>'sub');
drop policy if exists "private career certificate read" on storage.objects;
create policy "private career certificate read" on storage.objects for select to authenticated
using (bucket_id='career-certificates' and auth.jwt()->>'cvStorageEnabled'='true' and (storage.foldername(name))[1]=auth.jwt()->>'sub');
drop policy if exists "private career certificate delete" on storage.objects;
create policy "private career certificate delete" on storage.objects for delete to authenticated
using (bucket_id='career-certificates' and auth.jwt()->>'cvStorageEnabled'='true' and (storage.foldername(name))[1]=auth.jwt()->>'sub');
commit;
