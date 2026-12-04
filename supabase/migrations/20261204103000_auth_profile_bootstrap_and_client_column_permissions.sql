-- Bootstrap each Supabase Auth user with a unique profile and safe defaults.
create or replace function public.handle_new_auth_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  requested_handle text;
  safe_display_name text;
begin
  requested_handle := lower(trim(coalesce(new.raw_user_meta_data ->> 'handle', '')));
  if requested_handle = '' then
    requested_handle := 'user_' || replace(left(new.id::text, 8), '-', '');
  end if;

  if requested_handle !~ '^[a-z0-9_]{3,24}$' then
    raise exception 'Username must be 3-24 characters: lowercase letters, numbers or underscore.';
  end if;

  safe_display_name := trim(coalesce(
    new.raw_user_meta_data ->> 'display_name',
    split_part(coalesce(new.email, 'User'), '@', 1),
    'User'
  ));
  if safe_display_name = '' then safe_display_name := 'User'; end if;
  safe_display_name := left(safe_display_name, 80);

  insert into public.profiles (id, handle, display_name)
  values (new.id, requested_handle, safe_display_name)
  on conflict (id) do nothing;

  insert into public.communication_preferences (user_id)
  values (new.id)
  on conflict (user_id) do nothing;

  return new;
end;
$$;

revoke all on function public.handle_new_auth_user() from public, anon, authenticated;
drop trigger if exists on_auth_user_created_mikasa on auth.users;
create trigger on_auth_user_created_mikasa
after insert on auth.users
for each row execute function public.handle_new_auth_user();

-- Restrict authenticated clients to status-only changes on messages/invitations.
revoke update on public.direct_messages from authenticated;
grant update (status, updated_at) on public.direct_messages to authenticated;

revoke update on public.call_invitations from authenticated;
grant update (status, updated_at) on public.call_invitations to authenticated;

-- Participants may exchange SDP and end/update the state, but cannot rewrite
-- participant IDs or the invitation binding.
revoke update on public.call_sessions from authenticated;
grant update (status, offer_sdp, answer_sdp, updated_at)
on public.call_sessions to authenticated;

-- Users may edit their own public profile fields, not their primary identity.
revoke update on public.profiles from authenticated;
grant update (handle, display_name, avatar_url, bio, updated_at)
on public.profiles to authenticated;
