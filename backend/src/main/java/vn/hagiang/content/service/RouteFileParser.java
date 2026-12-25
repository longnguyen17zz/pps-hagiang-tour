package vn.hagiang.content.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.content.domain.GeoArea;

/** UC-23: reads a GeoJSON file holding exactly one line. */
@Component
class RouteFileParser {

	private static final int MAX_POINTS = 5_000;

	private static final int MAX_BYTES = 1024 * 1024;

	private final JsonMapper json;

	RouteFileParser(JsonMapper json) {
		this.json = json;
	}

	/** The line as a bare GeoJSON LineString with longitude and latitude only. */
	String parse(byte[] file) {
		if (file.length > MAX_BYTES) {
			throw new CmsRuleException("File tuyến đường tối đa 1 MB.");
		}
		JsonNode line;
		try {
			line = findLine(json.readTree(file));
		}
		catch (JacksonException ex) {
			throw new CmsRuleException("File không phải GeoJSON hợp lệ.");
		}
		JsonNode points = line.path("coordinates");
		if (points.size() < 2 || points.size() > MAX_POINTS) {
			throw new CmsRuleException("Tuyến đường cần từ 2 đến " + MAX_POINTS + " điểm.");
		}
		List<List<Double>> clean = new ArrayList<>();
		for (JsonNode point : points) {
			if (!point.path(0).isNumber() || !point.path(1).isNumber()
					|| !GeoArea.contains(point.path(1).doubleValue(), point.path(0).doubleValue())) {
				throw new CmsRuleException("Tuyến đường có điểm không hợp lệ hoặc nằm ngoài vùng Hà Giang.");
			}
			clean.add(List.of(point.path(0).doubleValue(), point.path(1).doubleValue()));
		}
		return json.writeValueAsString(Map.of("type", "LineString", "coordinates", clean));
	}

	private static JsonNode findLine(JsonNode node) {
		String type = node.path("type").asString("");
		if ("LineString".equals(type)) {
			return node;
		}
		if ("Feature".equals(type)) {
			return findLine(node.path("geometry"));
		}
		if ("FeatureCollection".equals(type) && node.path("features").size() == 1) {
			return findLine(node.path("features").path(0));
		}
		throw new CmsRuleException("File cần chứa đúng một đường (LineString).");
	}

}
