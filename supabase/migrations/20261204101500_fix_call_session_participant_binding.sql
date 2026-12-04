-- Keep WebRTC call sessions bound to the exact accepted invitation.
-- This prevents a signed-in participant from creating a session with unrelated
-- participant IDs while referencing somebody else's accepted invitation.

drop policy if exists "Participants create accepted call sessions" on public.call_sessions;
create policy "Participants create accepted call sessions"
on public.call_sessions
for insert
to authenticated
with check (
  (select auth.uid()) in (from_uid, to_uid)
  and exists (
    select 1
    from public.call_invitations i
    where i.id = invitation_id
      and i.status = 'ACCEPTED'
      and i.from_uid = call_sessions.from_uid
      and i.to_uid = call_sessions.to_uid
  )
);

drop policy if exists "Participants update call sessions" on public.call_sessions;
create policy "Participants update call sessions"
on public.call_sessions
for update
to authenticated
using ((select auth.uid()) in (from_uid, to_uid))
with check (
  (select auth.uid()) in (from_uid, to_uid)
  and exists (
    select 1
    from public.call_invitations i
    where i.id = invitation_id
      and i.from_uid = call_sessions.from_uid
      and i.to_uid = call_sessions.to_uid
      and i.status in ('ACCEPTED', 'ENDED')
  )
);
