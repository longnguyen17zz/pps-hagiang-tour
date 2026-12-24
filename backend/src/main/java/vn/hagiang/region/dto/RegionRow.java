package vn.hagiang.region.dto;

import java.util.UUID;

/** article: title of the region's introduction, null when there is none. */
public record RegionRow(UUID id, String nameVi, String nameEn, Double lat, Double lng, UUID contentId, String article) {
}
