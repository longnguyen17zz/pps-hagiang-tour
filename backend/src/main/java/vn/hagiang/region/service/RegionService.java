package vn.hagiang.region.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.hagiang.cms.domain.CmsNotFoundException;
import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.cms.service.AuditService;
import vn.hagiang.common.PublicDataChanged;
import vn.hagiang.content.domain.GeoArea;
import vn.hagiang.content.domain.Slugs;
import vn.hagiang.content.dto.Usage;
import vn.hagiang.content.service.ContentService;
import vn.hagiang.region.dto.LocalityForm;
import vn.hagiang.region.dto.LocalityRow;
import vn.hagiang.region.dto.RegionRow;
import vn.hagiang.region.repository.RegionRepository;

/** FR-CMS-09, UC-26. The seven regions are fixed (D-11); only their position can change. */
@Service
public class RegionService {

	private final RegionRepository regions;

	private final ContentService contents;

	private final AuditService audit;

	private final ApplicationEventPublisher events;

	RegionService(RegionRepository regions, ContentService contents, AuditService audit, ApplicationEventPublisher events) {
		this.regions = regions;
		this.contents = contents;
		this.audit = audit;
		this.events = events;
	}

	public List<RegionRow> regions() {
		return regions.findRegions();
	}

	public RegionRow region(UUID id) {
		return regions.findRegion(id).orElseThrow(CmsNotFoundException::new);
	}

	public List<LocalityRow> localities() {
		return regions.findLocalities();
	}

	public LocalityRow locality(UUID id) {
		return regions.findLocality(id).orElseThrow(CmsNotFoundException::new);
	}

	@Transactional
	public void moveRegion(CmsPrincipal actor, UUID id, Double lat, Double lng) {
		checkPosition(lat, lng);
		RegionRow before = region(id);
		regions.updateLocation(id, lat, lng);
		audit.record(actor.id(), "REGION_CHANGED", "region", id, position(before.lat(), before.lng()), position(lat, lng));
		events.publishEvent(new PublicDataChanged());
	}

	@Transactional
	public UUID createLocality(CmsPrincipal actor, UUID regionId, LocalityForm form) {
		checkPosition(form.lat(), form.lng());
		region(regionId);
		String code = Slugs.from(form.nameVi()).replace('-', '_').toUpperCase(Locale.ROOT);
		if (code.isEmpty()) {
			throw new CmsRuleException("Tên tiếng Việt cần có chữ hoặc số.");
		}
		UUID id = regions.insertLocality(regionId, code, form)
			.orElseThrow(() -> new CmsRuleException("Đã có làng cùng tên. Thêm tên khu vực vào để phân biệt."));
		audit.record(actor.id(), "LOCALITY_CREATED", "locality", id, null, summary(form));
		return id;
	}

	@Transactional
	public void updateLocality(CmsPrincipal actor, UUID id, LocalityForm form) {
		checkPosition(form.lat(), form.lng());
		LocalityRow b = locality(id);
		regions.updateLocality(id, form);
		audit.record(actor.id(), "LOCALITY_CHANGED", "locality", id,
				summary(new LocalityForm(b.nameVi(), b.nameEn(), b.lat(), b.lng(), b.loopKm())), summary(form));
		events.publishEvent(new PublicDataChanged());
	}

	/** UC-26 A1. */
	@Transactional
	public void deleteLocality(CmsPrincipal actor, UUID id) {
		LocalityRow b = locality(id);
		List<Usage> usages = contents.usages(id);
		if (!usages.isEmpty()) {
			throw new CmsRuleException(ContentService.inUse(usages));
		}
		try {
			regions.deleteLocality(id);
		}
		catch (DataIntegrityViolationException ex) {
			throw new CmsRuleException("Làng vừa được gắn vào một bài, không xóa được.");
		}
		audit.record(actor.id(), "LOCALITY_DELETED", "locality", id,
				summary(new LocalityForm(b.nameVi(), b.nameEn(), b.lat(), b.lng(), b.loopKm())), null);
	}

	private static void checkPosition(Double lat, Double lng) {
		if (!GeoArea.isValidPair(lat, lng)) {
			throw new CmsRuleException(GeoArea.MESSAGE);
		}
	}

	/** LinkedHashMap because positions may be null. */
	private static Map<String, Object> position(Double lat, Double lng) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("lat", lat);
		map.put("lng", lng);
		return map;
	}

	private static Map<String, Object> summary(LocalityForm f) {
		Map<String, Object> map = position(f.lat(), f.lng());
		map.put("name_vi", f.nameVi());
		map.put("name_en", f.nameEn());
		map.put("loop_km", f.loopKm());
		return map;
	}

}
