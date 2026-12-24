package vn.hagiang.region.dto;

import java.util.UUID;

public record LocalityRow(UUID id, UUID regionId, String regionName, String nameVi, String nameEn, Double lat, Double lng,
		Integer loopKm) {
}
