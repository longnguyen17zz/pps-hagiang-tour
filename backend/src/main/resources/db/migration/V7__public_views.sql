-- HG-07: the only things the public API reads. Unpublished items, translations that are not ready
-- and photos without rights (D-20) are filtered here, so no query can forget to.

CREATE VIEW public_item AS
SELECT c.id, c.kind, t.locale, t.slug, t.title, t.summary, t.body, t.seo_title, t.seo_description, c.checked_at, c.published_at
FROM content_item c JOIN translation t ON t.content_id = c.id AND t.is_ready
WHERE c.status = 'PUBLISHED';

-- Region names are fixed (D-11); content_id and slug are null until an introduction is public in that language.
CREATE VIEW public_region AS
SELECT r.id, l.locale, r.code, CASE l.locale WHEN 'vi' THEN r.name_vi ELSE r.name_en END AS name, r.sort_order, r.location,
       i.id AS content_id, i.slug
FROM region r CROSS JOIN (VALUES ('en'), ('vi')) AS l (locale)
LEFT JOIN public_item i ON i.id = r.content_id AND i.locale = l.locale;

CREATE VIEW public_locality AS
SELECT v.id, l.locale, v.code, CASE l.locale WHEN 'vi' THEN v.name_vi ELSE v.name_en END AS name
FROM locality v CROSS JOIN (VALUES ('en'), ('vi')) AS l (locale);

-- The license is valid through license_expires_at, counted in Vietnam.
CREATE VIEW public_photo AS
SELECT u.content_id, l.locale, u.position, m.id, m.width, m.height,
       CASE l.locale WHEN 'vi' THEN u.alt_vi ELSE u.alt_en END AS alt,
       CASE l.locale WHEN 'vi' THEN u.caption_vi ELSE u.caption_en END AS caption,
       u.is_illustrative, m.author, m.license, m.source_url
FROM media_usage u
JOIN content_item c ON c.id = u.content_id AND c.status = 'PUBLISHED'
JOIN media_asset m ON m.id = u.media_id
CROSS JOIN (VALUES ('en'), ('vi')) AS l (locale)
WHERE m.consent_status <> 'MISSING'
  AND (m.license_expires_at IS NULL OR m.license_expires_at >= (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date);
