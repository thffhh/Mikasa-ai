create schema if not exists private;
revoke all on schema private from public, anon;
grant usage on schema private to authenticated;
alter function public.is_mikasa_admin() set schema private;
revoke all on function private.is_mikasa_admin() from public, anon;
grant execute on function private.is_mikasa_admin() to authenticated;

-- Realtime is used for active chat and call signaling. It is not a TURN relay
-- and does not itself provide push delivery when the app is backgrounded.
do $$
declare t text;
begin
  foreach t in array array['chat_messages','conversations'] loop
    if not exists (
      select 1 from pg_publication_tables
      where pubname = 'supabase_realtime'
        and schemaname = 'public'
        and tablename = t
    ) then
      execute format('alter publication supabase_realtime add table public.%I', t);
    end if;
  end loop;
end $$;
