-- Public downloads for approved companion assets; writes remain admin-only.
insert into storage.buckets (
  id,
  name,
  public,
  file_size_limit,
  allowed_mime_types
)
values (
  'mikasa-assets',
  'mikasa-assets',
  true,
  52428800,
  array[
    'image/png',
    'image/jpeg',
    'image/webp',
    'audio/mpeg',
    'audio/ogg',
    'audio/wav',
    'audio/mp4',
    'model/gltf-binary',
    'model/gltf+json',
    'application/octet-stream',
    'video/mp4'
  ]
)
on conflict (id) do update
set
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

create policy "mikasa_assets_admin_insert"
on storage.objects
for insert
to authenticated
with check (
  bucket_id = 'mikasa-assets'
  and (select private.is_mikasa_admin())
);

create policy "mikasa_assets_admin_update"
on storage.objects
for update
to authenticated
using (
  bucket_id = 'mikasa-assets'
  and (select private.is_mikasa_admin())
)
with check (
  bucket_id = 'mikasa-assets'
  and (select private.is_mikasa_admin())
);

create policy "mikasa_assets_admin_delete"
on storage.objects
for delete
to authenticated
using (
  bucket_id = 'mikasa-assets'
  and (select private.is_mikasa_admin())
);
