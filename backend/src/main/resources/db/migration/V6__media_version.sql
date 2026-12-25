-- Two people changing one photo: the later save must not undo the earlier one unseen.
alter table media_asset add column version integer not null default 0;
