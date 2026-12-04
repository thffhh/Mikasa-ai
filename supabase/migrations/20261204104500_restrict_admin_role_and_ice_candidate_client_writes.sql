revoke insert, update, delete on public.admin_users from authenticated;
grant select on public.admin_users to authenticated;
revoke update, delete on public.call_ice_candidates from authenticated;