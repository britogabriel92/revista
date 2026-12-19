-- Cole no Supabase: SQL Editor > New query > Run (uma vez só)
insert into storage.buckets (id, name, public) values ('revista','revista',false) on conflict (id) do nothing;

create policy "revista: so o dono" on storage.objects for all to authenticated
  using (bucket_id='revista' and (storage.foldername(name))[1]=auth.uid()::text)
  with check (bucket_id='revista' and (storage.foldername(name))[1]=auth.uid()::text);

create table if not exists public.sync (
  owner uuid primary key default auth.uid(),
  rev bigint not null,
  device text,
  updated_at timestamptz default now()
);
alter table public.sync enable row level security;
create policy "sync: so o dono" on public.sync for all to authenticated
  using (owner=auth.uid()) with check (owner=auth.uid());
