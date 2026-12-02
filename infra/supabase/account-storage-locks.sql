-- Apply before enabling delete-account. Denies storage access to a deleted UID even
-- while its previously issued Firebase JWT is still unexpired.
begin;
create table if not exists public.account_storage_locks (uid text primary key, created_at timestamptz not null default now());
alter table public.account_storage_locks enable row level security;
revoke all on public.account_storage_locks from anon, authenticated;
grant select on public.account_storage_locks to authenticated;
grant all on public.account_storage_locks to service_role;
drop policy if exists "read own storage lock" on public.account_storage_locks;
create policy "read own storage lock" on public.account_storage_locks for select to authenticated using (uid = auth.jwt()->>'sub');

-- RESTRICTIVE policies add a deny condition to existing permissive policies.
drop policy if exists "deny locked storage identities" on storage.objects;
create policy "deny locked storage identities" on storage.objects as restrictive for all to authenticated
  using (not exists(select 1 from public.account_storage_locks where uid = auth.jwt()->>'sub'))
  with check (not exists(select 1 from public.account_storage_locks where uid = auth.jwt()->>'sub'));
drop policy if exists "deny locked CV sharing identities" on public.cv_shares;
create policy "deny locked CV sharing identities" on public.cv_shares as restrictive for all to authenticated
  using (not exists(select 1 from public.account_storage_locks where uid = auth.jwt()->>'sub'))
  with check (not exists(select 1 from public.account_storage_locks where uid = auth.jwt()->>'sub'));
commit;
