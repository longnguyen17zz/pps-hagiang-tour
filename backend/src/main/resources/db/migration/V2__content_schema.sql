-- HG-04: content, sources, media, approval and CMS accounts, per docs/ba/data-dictionary-erd.md.
-- Visitor tables (P1) come with HG-15.

-- CMS accounts and audit trail -------------------------------------------------

CREATE TABLE cms_user (
    id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    email         text NOT NULL,
    password_hash text NOT NULL,
    roles         text[] NOT NULL DEFAULT '{}'
        CHECK (roles <@ ARRAY['EDITOR', 'PUBLISHER', 'ADMIN'] AND array_position(roles, NULL) IS NULL),
    is_active     boolean NOT NULL DEFAULT true,
    last_login_at timestamptz
);
CREATE UNIQUE INDEX cms_user_email_key ON cms_user (lower(email));

CREATE TABLE audit_log (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id   uuid REFERENCES cms_user, -- null when no account is known, e.g. a failed login
    action     text NOT NULL,
    entity     text NOT NULL,
    entity_id  uuid,
    before     jsonb,
    after      jsonb,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX audit_log_entity_idx ON audit_log (entity, entity_id, created_at);
CREATE INDEX audit_log_actor_idx ON audit_log (actor_id, created_at);

-- FR-CMS-03: entries can be added, never changed or removed.
CREATE FUNCTION audit_log_append_only() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only' USING ERRCODE = 'restrict_violation';
END $$;
CREATE TRIGGER audit_log_append_only BEFORE UPDATE OR DELETE OR TRUNCATE ON audit_log
    FOR EACH STATEMENT EXECUTE FUNCTION audit_log_append_only();

-- Shared part of all content ---------------------------------------------------

CREATE TABLE content_item (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    kind         text NOT NULL CHECK (kind IN ('REGION', 'PLACE', 'ITINERARY', 'SERVICE', 'GUIDE')),
    status       text NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'IN_REVIEW', 'PUBLISHED', 'ARCHIVED')),
    checked_at   date,
    check_due_at date,
    created_by   uuid NOT NULL REFERENCES cms_user,
    reviewed_by  uuid REFERENCES cms_user,
    reviewed_at  timestamptz,
    published_at timestamptz,
    version      integer NOT NULL DEFAULT 0,
    UNIQUE (id, kind), -- target of the (content_id, kind) keys below
    CONSTRAINT published_is_reviewed CHECK (status <> 'PUBLISHED'
        OR num_nulls(checked_at, reviewed_by, reviewed_at, published_at) = 0)
);
CREATE INDEX content_item_kind_status_idx ON content_item (kind, status);

CREATE TABLE content_revision (
    content_id uuid NOT NULL REFERENCES content_item,
    version    integer NOT NULL,
    snapshot   jsonb NOT NULL,
    created_by uuid NOT NULL REFERENCES cms_user,
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (content_id, version)
);

CREATE TABLE approval_flow (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    content_id   uuid NOT NULL REFERENCES content_item,
    status       text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    submitted_by uuid NOT NULL REFERENCES cms_user,
    submitted_at timestamptz NOT NULL DEFAULT now(),
    approver_id  uuid REFERENCES cms_user,
    decided_at   timestamptz,
    comment      text,
    batch_id     uuid,
    CONSTRAINT decision_is_recorded CHECK (CASE status
        WHEN 'PENDING' THEN num_nonnulls(approver_id, decided_at) = 0
        WHEN 'CANCELLED' THEN true
        ELSE num_nulls(approver_id, decided_at) = 0 END),
    CONSTRAINT rejection_has_reason CHECK (status <> 'REJECTED' OR coalesce(comment, '') ~ '\S')
);
CREATE UNIQUE INDEX approval_flow_one_pending ON approval_flow (content_id) WHERE status = 'PENDING';
CREATE INDEX approval_flow_content_idx ON approval_flow (content_id, submitted_at);
CREATE INDEX approval_flow_batch_idx ON approval_flow (batch_id) WHERE batch_id IS NOT NULL;

CREATE TABLE translation (
    content_id      uuid NOT NULL,
    kind            text NOT NULL,
    locale          text NOT NULL CHECK (locale IN ('en', 'vi')),
    slug            text NOT NULL CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    title           text NOT NULL,
    summary         text,
    body            text,
    seo_title       text,
    seo_description text,
    is_ready        boolean NOT NULL DEFAULT false,
    PRIMARY KEY (content_id, locale),
    UNIQUE (locale, kind, slug),
    FOREIGN KEY (content_id, kind) REFERENCES content_item (id, kind) ON DELETE CASCADE
);

CREATE TABLE content_section (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    content_id  uuid NOT NULL REFERENCES content_item ON DELETE CASCADE,
    locale      text NOT NULL CHECK (locale IN ('en', 'vi')),
    section_key text NOT NULL CHECK (section_key IN ('HIGHLIGHT', 'TIP', 'OPENING', 'FEE', 'PRICE', 'REQUIREMENT',
        'GETTING_THERE', 'GETTING_AROUND', 'FUEL', 'WEATHER', 'FOOD', 'STAY_ADVICE', 'NOTICE')),
    position    integer NOT NULL,
    heading     text,
    body        text NOT NULL,
    UNIQUE (content_id, locale, section_key, position) DEFERRABLE
);

CREATE TABLE faq_item (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    content_id uuid NOT NULL REFERENCES content_item ON DELETE CASCADE,
    locale     text NOT NULL CHECK (locale IN ('en', 'vi')),
    position   integer NOT NULL,
    question   text NOT NULL,
    answer     text NOT NULL,
    UNIQUE (content_id, locale, position) DEFERRABLE
);

-- Sources and media ------------------------------------------------------------

CREATE TABLE source (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    type         text NOT NULL CHECK (type IN ('FIELD', 'OFFICIAL', 'INTERVIEW', 'WEB')),
    title        text NOT NULL,
    url          text CHECK (url ~* '^https?://'),
    collected_by text,
    collected_at date,
    rights_note  text
);

CREATE TABLE content_source (
    content_id uuid NOT NULL REFERENCES content_item ON DELETE CASCADE,
    source_id  uuid NOT NULL REFERENCES source,
    PRIMARY KEY (content_id, source_id)
);
CREATE INDEX content_source_source_idx ON content_source (source_id);

CREATE TABLE media_asset (
    id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    storage_key        text NOT NULL UNIQUE,
    mime               text NOT NULL,
    width              integer NOT NULL CHECK (width > 0),
    height             integer NOT NULL CHECK (height > 0),
    checksum           text NOT NULL,
    author             text NOT NULL CHECK (author ~ '\S'),
    license            text NOT NULL CHECK (license ~ '\S'),
    source_url         text CHECK (source_url ~* '^https?://'),
    license_expires_at date,
    shows_people       boolean NOT NULL,
    consent_status     text NOT NULL DEFAULT 'MISSING' CHECK (consent_status IN ('NOT_NEEDED', 'OBTAINED', 'MISSING')),
    consent_ref        text
);
CREATE INDEX media_asset_license_expiry_idx ON media_asset (license_expires_at);

CREATE TABLE media_usage (
    content_id      uuid NOT NULL REFERENCES content_item ON DELETE CASCADE,
    media_id        uuid NOT NULL REFERENCES media_asset,
    position        integer NOT NULL,
    alt_vi          text,
    alt_en          text,
    caption_vi      text,
    caption_en      text,
    is_illustrative boolean NOT NULL DEFAULT false,
    PRIMARY KEY (content_id, media_id),
    UNIQUE (content_id, position) DEFERRABLE
);
CREATE INDEX media_usage_media_idx ON media_usage (media_id);

-- Regions ----------------------------------------------------------------------
-- The constant "kind" columns let foreign keys prove that, say, a place row
-- belongs to a PLACE item.

CREATE TABLE region (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    code       text NOT NULL UNIQUE,
    name_vi    text NOT NULL,
    name_en    text NOT NULL,
    sort_order integer NOT NULL,
    location   geography(Point, 4326),
    content_id uuid UNIQUE,
    kind       text GENERATED ALWAYS AS ('REGION') STORED,
    FOREIGN KEY (content_id, kind) REFERENCES content_item (id, kind)
);

CREATE TABLE locality (
    id        uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    region_id uuid NOT NULL REFERENCES region,
    code      text NOT NULL UNIQUE,
    name_vi   text NOT NULL,
    name_en   text NOT NULL,
    location  geography(Point, 4326),
    loop_km   integer CHECK (loop_km >= 0),
    UNIQUE (region_id, id) -- keeps a listing's locality inside its region
);

-- D-11, in route order. Coordinates come from the data team.
INSERT INTO region (code, name_vi, name_en, sort_order) VALUES
    ('HA_GIANG_CITY', 'TP Hà Giang', 'Ha Giang City', 1),
    ('QUAN_BA', 'Quản Bạ', 'Quan Ba', 2),
    ('YEN_MINH', 'Yên Minh', 'Yen Minh', 3),
    ('LUNG_CU', 'Lũng Cú', 'Lung Cu', 4),
    ('DONG_VAN', 'Đồng Văn', 'Dong Van', 5),
    ('MEO_VAC', 'Mèo Vạc', 'Meo Vac', 6),
    ('DU_GIA', 'Du Già', 'Du Gia', 7);

-- Places -----------------------------------------------------------------------

CREATE TABLE place (
    content_id        uuid PRIMARY KEY,
    kind              text GENERATED ALWAYS AS ('PLACE') STORED,
    category          text NOT NULL CHECK (category IN
        ('VIEWPOINT', 'VILLAGE', 'MARKET', 'PASS', 'CAVE', 'HERITAGE', 'OTHER')),
    region_id         uuid NOT NULL REFERENCES region,
    locality_id       uuid,
    location          geography(Point, 4326),
    address_current   text,
    visit_minutes_min integer CHECK (visit_minutes_min > 0),
    visit_minutes_max integer CHECK (visit_minutes_max >= visit_minutes_min),
    FOREIGN KEY (content_id, kind) REFERENCES content_item (id, kind) ON DELETE CASCADE,
    FOREIGN KEY (region_id, locality_id) REFERENCES locality (region_id, id)
);
CREATE INDEX place_region_category_idx ON place (region_id, category);
CREATE INDEX place_locality_idx ON place (locality_id);
CREATE INDEX place_location_idx ON place USING gist (location);

-- Itineraries ------------------------------------------------------------------

CREATE TABLE itinerary (
    content_id  uuid PRIMARY KEY,
    kind        text GENERATED ALWAYS AS ('ITINERARY') STORED,
    days        integer NOT NULL CHECK (days > 0),
    difficulty  text,
    distance_km numeric(6, 1) CHECK (distance_km >= 0),
    path        geography(LineString, 4326),
    FOREIGN KEY (content_id, kind) REFERENCES content_item (id, kind) ON DELETE CASCADE
);

CREATE TABLE itinerary_day (
    id                  uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    itinerary_id        uuid NOT NULL REFERENCES itinerary ON DELETE CASCADE,
    day_no              integer NOT NULL CHECK (day_no > 0),
    title_vi            text,
    title_en            text,
    summary_vi          text,
    summary_en          text,
    distance_km         numeric(6, 1) CHECK (distance_km >= 0),
    travel_minutes      integer CHECK (travel_minutes >= 0),
    meals               text[] NOT NULL DEFAULT '{}'
        CHECK (meals <@ ARRAY['BREAKFAST', 'LUNCH', 'DINNER'] AND array_position(meals, NULL) IS NULL),
    overnight_region_id uuid REFERENCES region,
    UNIQUE (itinerary_id, day_no) DEFERRABLE
);
CREATE INDEX itinerary_day_overnight_idx ON itinerary_day (overnight_region_id);

CREATE TABLE itinerary_stop (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    day_id          uuid NOT NULL REFERENCES itinerary_day ON DELETE CASCADE,
    position        integer NOT NULL,
    place_id        uuid REFERENCES place,
    suggested_time  time,
    note_vi         text,
    note_en         text,
    leg_distance_km numeric(6, 1) CHECK (leg_distance_km >= 0),
    leg_minutes     integer CHECK (leg_minutes >= 0),
    UNIQUE (day_id, position) DEFERRABLE
);
CREATE INDEX itinerary_stop_place_idx ON itinerary_stop (place_id);

-- Reference directory (D-01: contact details only) -----------------------------

CREATE TABLE service_listing (
    content_id       uuid PRIMARY KEY,
    kind             text GENERATED ALWAYS AS ('SERVICE') STORED,
    category         text NOT NULL,
    subtype          text,
    region_id        uuid NOT NULL REFERENCES region,
    locality_id      uuid,
    location         geography(Point, 4326),
    name             text NOT NULL,
    address          text,
    phone            text,
    website          text CHECK (website ~* '^https?://'),
    rents_motorbike  boolean, -- null: not known
    price_min        integer CHECK (price_min >= 0),
    price_max        integer CHECK (price_max >= price_min),
    price_unit       text CHECK (price_unit IN ('PER_NIGHT', 'PER_DAY', 'PER_PERSON')),
    operating_status text NOT NULL DEFAULT 'UNKNOWN'
        CHECK (operating_status IN ('UNKNOWN', 'REPORTED_OPEN', 'REPORTED_CLOSED')),
    CONSTRAINT category_and_subtype CHECK (CASE category
        WHEN 'STAY' THEN subtype IS NULL OR subtype IN ('HOMESTAY', 'HOTEL', 'HOSTEL', 'RESORT')
        WHEN 'FOOD' THEN subtype IS NULL OR subtype IN ('RESTAURANT', 'CAFE')
        WHEN 'VEHICLE_RENTAL' THEN subtype IS NULL OR subtype IN ('SEMI_AUTO', 'MANUAL', 'EASY_RIDER')
        ELSE category IN ('TRANSPORT', 'TOUR_OPERATOR', 'OTHER') AND subtype IS NULL END),
    CONSTRAINT price_has_unit CHECK (num_nonnulls(price_min, price_max) = 0 OR price_unit IS NOT NULL),
    FOREIGN KEY (content_id, kind) REFERENCES content_item (id, kind) ON DELETE CASCADE,
    FOREIGN KEY (region_id, locality_id) REFERENCES locality (region_id, id)
);
CREATE INDEX service_listing_region_category_idx ON service_listing (region_id, category, subtype);
CREATE INDEX service_listing_locality_idx ON service_listing (locality_id);
CREATE INDEX service_listing_location_idx ON service_listing USING gist (location);

CREATE TABLE transport_route (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id      uuid NOT NULL REFERENCES service_listing ON DELETE CASCADE,
    origin_vi       text NOT NULL,
    origin_en       text NOT NULL,
    destination_vi  text NOT NULL,
    destination_en  text NOT NULL,
    vehicle_type    text,
    duration_min    integer CHECK (duration_min > 0),
    duration_max    integer CHECK (duration_max >= duration_min),
    price_min       integer CHECK (price_min >= 0),
    price_max       integer CHECK (price_max >= price_min),
    departure_times time[] NOT NULL DEFAULT '{}',
    pickup_note_vi  text,
    pickup_note_en  text
);
CREATE INDEX transport_route_service_idx ON transport_route (service_id);

-- Guides -----------------------------------------------------------------------

CREATE TABLE guide (
    content_id uuid PRIMARY KEY,
    kind       text GENERATED ALWAYS AS ('GUIDE') STORED,
    topic      text NOT NULL CHECK (topic IN
        ('SEASON', 'PERMIT', 'LICENSE', 'SAFETY', 'TRANSPORT', 'HOLIDAY', 'CULTURE', 'OTHER')),
    FOREIGN KEY (content_id, kind) REFERENCES content_item (id, kind) ON DELETE CASCADE
);

CREATE TABLE month_note (
    content_id   uuid NOT NULL REFERENCES guide ON DELETE CASCADE,
    month        integer NOT NULL CHECK (month BETWEEN 1 AND 12),
    temp_min     integer,
    temp_max     integer CHECK (temp_max >= temp_min),
    weather_vi   text,
    weather_en   text,
    highlight_vi text,
    highlight_en text,
    crowd_level  text CHECK (crowd_level IN ('LOW', 'MEDIUM', 'HIGH')),
    PRIMARY KEY (content_id, month)
);
