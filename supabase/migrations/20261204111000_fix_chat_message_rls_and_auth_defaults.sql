-- Ensure newly created users receive workspace defaults as well.
drop policy if exists owner_all on public.chat_messages;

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
  insert into public.user_settings (user_id)
  values (new.id)
  on conflict (user_id) do nothing;
  return new;
end;
$$;
