-- Add covering indexes for foreign keys used by owner-scoped queries.
create index if not exists action_logs_user_id_idx on public.action_logs (user_id);
create index if not exists admin_config_updated_by_idx on public.admin_config (updated_by);
create index if not exists audit_logs_actor_uid_idx on public.audit_logs (actor_uid);
create index if not exists chat_messages_user_id_idx on public.chat_messages (user_id);
create index if not exists library_items_user_id_idx on public.library_items (user_id);
create index if not exists media_history_user_id_idx on public.media_history (user_id);
create index if not exists user_projects_user_id_idx on public.user_projects (user_id);
create index if not exists user_tasks_project_id_idx on public.user_tasks (project_id);
create index if not exists user_tasks_user_id_idx on public.user_tasks (user_id);
create index if not exists workspace_windows_user_id_idx on public.workspace_windows (user_id);

-- Separate admin write policies from read policies to avoid duplicate
-- permissive SELECT policy evaluation.
drop policy if exists admin_config_admin_write on public.admin_config;
create policy admin_config_admin_insert on public.admin_config
for insert to authenticated with check ((select private.is_mikasa_admin()));
create policy admin_config_admin_update on public.admin_config
for update to authenticated using ((select private.is_mikasa_admin()))
with check ((select private.is_mikasa_admin()));
create policy admin_config_admin_delete on public.admin_config
for delete to authenticated using ((select private.is_mikasa_admin()));

drop policy if exists characters_admin_write on public.characters;
create policy characters_admin_insert on public.characters
for insert to authenticated with check ((select private.is_mikasa_admin()));
create policy characters_admin_update on public.characters
for update to authenticated using ((select private.is_mikasa_admin()))
with check ((select private.is_mikasa_admin()));
create policy characters_admin_delete on public.characters
for delete to authenticated using ((select private.is_mikasa_admin()));
