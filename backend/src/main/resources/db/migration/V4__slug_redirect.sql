-- HG-05c, D-19: addresses that were public once and now lead to the item's current address.
CREATE TABLE slug_redirect (
    locale     text NOT NULL CHECK (locale IN ('en', 'vi')),
    kind       text NOT NULL,
    old_slug   text NOT NULL,
    content_id uuid NOT NULL,
    PRIMARY KEY (locale, kind, old_slug),
    FOREIGN KEY (content_id, kind) REFERENCES content_item (id, kind) ON DELETE CASCADE
);
CREATE INDEX slug_redirect_content_idx ON slug_redirect (content_id);
