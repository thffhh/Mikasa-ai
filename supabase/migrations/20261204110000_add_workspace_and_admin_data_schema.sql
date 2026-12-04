
-- Workspace data model corresponding to the existing Android app models.
create or replace function public.is_mikasa_admin()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1 from public.admin_users a
    where a.user_id = (select auth.uid())
  );
$$;
revoke all on function public.is_mikasa_admin() from public, anon;
grant execute on function public.is_mikasa_admin() to authenticated;

create table if not exists public.user_settings (
  user_id uuid primary key references auth.users(id) on delete cascade,
  active_companion_id text not null default 'mikasa' check (active_companion_id in ('mikasa','eren')),
  preferred_language text not null default 'en-US',
  low_performance_mode boolean not null default false,
  floating_assistant_opt_in boolean not null default false,
  updated_at timestamptz not null default now()
);

create table if not exists public.conversations (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  companion_id text not null default 'mikasa' check (companion_id in ('mikasa','eren')),
  title text not null default '',
  last_message text not null default '',
  archived boolean not null default false,
  temporary boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists conversations_user_updated_idx on public.conversations(user_id, updated_at desc);

create table if not exists public.chat_messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  companion_id text not null default 'mikasa' check (companion_id in ('mikasa','eren')),
  role text not null check (role in ('user','model','system')),
  content text not null,
  emotion text not null default 'Neutral',
  attachment_label text,
  created_at timestamptz not null default now()
);
create index if not exists chat_messages_conversation_created_idx on public.chat_messages(conversation_id, created_at);

create table if not exists public.companion_memories (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  companion_id text not null default 'mikasa' check (companion_id in ('mikasa','eren')),
  title text not null default '',
  content text not null default '',
  source text not null default 'Chat',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists companion_memories_user_created_idx on public.companion_memories(user_id, created_at desc);

create table if not exists public.workspace_apps (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  package_name text not null,
  app_name text not null,
  category text not null default 'Other',
  operating_mode text not null default 'NATIVE',
  compatibility_reason text not null default '',
  web_url text,
  pinned boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(user_id, package_name)
);

create table if not exists public.workspace_windows (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null default '',
  window_type text not null default 'AI_CHAT',
  target_package text,
  url_or_path text,
  note_content text,
  minimized boolean not null default false,
  maximized boolean not null default false,
  pos_x double precision not null default 16,
  pos_y double precision not null default 24,
  width_dp double precision not null default 320,
  height_dp double precision not null default 380,
  z_index bigint not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.user_projects (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  description text not null default '',
  status text not null default 'ACTIVE',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.user_tasks (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  project_id uuid references public.user_projects(id) on delete set null,
  title text not null,
  notes text not null default '',
  priority text not null default 'MEDIUM',
  completed boolean not null default false,
  due_label text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.media_history (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  source_type text not null default 'YOUTUBE',
  uri_or_video_id text not null,
  position_ms bigint not null default 0,
  favorite boolean not null default false,
  ai_summary text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.action_logs (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  companion_id text not null default 'mikasa' check (companion_id in ('mikasa','eren')),
  command text not null default '',
  tool_name text not null default '',
  status text not null default 'EXECUTED',
  details text not null default '',
  created_at timestamptz not null default now()
);

create table if not exists public.library_items (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  mime_type text not null default 'text/plain',
  summary text not null default '',
  content_snippet text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.characters (
  id text primary key check (id in ('mikasa','eren')),
  name text not null,
  gender text not null default 'Female',
  tagline text not null default '',
  personality text not null default '',
  system_prompt text not null default '',
  voice_pitch double precision not null default 1,
  voice_rate double precision not null default 1,
  voice_name text not null default '',
  voice_language_tag text not null default 'bn-BD',
  voice_asset_url text not null default '',
  accent_color_hex text not null default '#F43F5E',
  enabled boolean not null default true,
  version bigint not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.admin_config (
  id text primary key check (id = 'global'),
  default_model text not null default 'gemini-3.8-flash',
  fast_model text not null default 'gemini-3.5-flash-lite',
  reasoning_model text not null default 'gemini-4-argon',
  youtube_enabled boolean not null default true,
  virtual_web_enabled boolean not null default true,
  floating_mode_allowed boolean not null default true,
  voice_enabled boolean not null default true,
  maintenance_mode boolean not null default false,
  updated_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
insert into public.admin_config(id) values ('global') on conflict (id) do nothing;

create table if not exists public.audit_logs (
  id uuid primary key default gen_random_uuid(),
  actor_uid uuid references auth.users(id) on delete set null,
  actor_email text not null default '',
  action text not null,
  target text not null default '',
  created_at timestamptz not null default now()
);

-- All user-owned workspace tables use the same owner-only access pattern.
do $$
declare t text;
begin
  foreach t in array array[
    'user_settings','conversations','chat_messages','companion_memories',
    'workspace_apps','workspace_windows','user_projects','user_tasks',
    'media_history','action_logs','library_items'
  ] loop
    execute format('alter table public.%I enable row level security', t);
    execute format('drop policy if exists owner_all on public.%I', t);
    execute format(
      'create policy owner_all on public.%I for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id)',
      t
    );
  end loop;
end $$;

-- A message must belong to a conversation owned by the same authenticated user.
drop policy if exists owner_all on public.chat_messages;
drop policy if exists message_conversation_owner on public.chat_messages;
create policy message_conversation_owner on public.chat_messages
for all to authenticated
using (
  (select auth.uid()) = user_id
  and exists (select 1 from public.conversations c where c.id = conversation_id and c.user_id = (select auth.uid()))
)
with check (
  (select auth.uid()) = user_id
  and exists (select 1 from public.conversations c where c.id = conversation_id and c.user_id = (select auth.uid()))
);

alter table public.characters enable row level security;
drop policy if exists characters_read_authenticated on public.characters;
create policy characters_read_authenticated on public.characters
for select to authenticated using (true);
drop policy if exists characters_admin_write on public.characters;
create policy characters_admin_write on public.characters
for all to authenticated using ((select public.is_mikasa_admin()))
with check ((select public.is_mikasa_admin()));

alter table public.admin_config enable row level security;
drop policy if exists admin_config_read_authenticated on public.admin_config;
create policy admin_config_read_authenticated on public.admin_config
for select to authenticated using (true);
drop policy if exists admin_config_admin_write on public.admin_config;
create policy admin_config_admin_write on public.admin_config
for all to authenticated using ((select public.is_mikasa_admin()))
with check ((select public.is_mikasa_admin()));

alter table public.audit_logs enable row level security;
drop policy if exists audit_logs_admin_read on public.audit_logs;
create policy audit_logs_admin_read on public.audit_logs
for select to authenticated using ((select public.is_mikasa_admin()));
drop policy if exists audit_logs_owner_insert on public.audit_logs;
create policy audit_logs_owner_insert on public.audit_logs
for insert to authenticated with check ((select auth.uid()) = actor_uid);

-- Keep API access explicit: no anon access; authenticated access is still bounded by RLS.
grant select, insert, update, delete on
  public.user_settings, public.conversations, public.chat_messages,
  public.companion_memories, public.workspace_apps, public.workspace_windows,
  public.user_projects, public.user_tasks, public.media_history,
  public.action_logs, public.library_items
to authenticated;
grant select on public.characters, public.admin_config to authenticated;
grant insert, update, delete on public.characters, public.admin_config to authenticated;
grant select, insert on public.audit_logs to authenticated;
