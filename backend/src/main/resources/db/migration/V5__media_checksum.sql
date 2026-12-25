-- HG-06, UC-24 A4: one photo is stored once.
CREATE UNIQUE INDEX media_asset_checksum_key ON media_asset (checksum);
