package vn.hagiang.content.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import vn.hagiang.common.PublicApi;
import vn.hagiang.content.domain.ContentMovedException;
import vn.hagiang.content.domain.Lang;
import vn.hagiang.content.dto.PublicViews.FeatureCollection;
import vn.hagiang.content.dto.PublicViews.GuideDetail;
import vn.hagiang.content.dto.PublicViews.Guides;
import vn.hagiang.content.dto.PublicViews.Itineraries;
import vn.hagiang.content.dto.PublicViews.ItineraryDetail;
import vn.hagiang.content.dto.PublicViews.PhotoCredits;
import vn.hagiang.content.dto.PublicViews.PlaceDetail;
import vn.hagiang.content.dto.PublicViews.PlacePage;
import vn.hagiang.content.dto.PublicViews.RegionDetail;
import vn.hagiang.content.dto.PublicViews.Regions;
import vn.hagiang.content.dto.PublicViews.SearchResults;
import vn.hagiang.content.dto.PublicViews.Services;
import vn.hagiang.content.dto.PublicViews.Sitemap;
import vn.hagiang.content.dto.PublicViews.TransportRoutes;
import vn.hagiang.content.service.PublicContentService;

/** Filters are plain text here because a wrong one is ignored (UC-01 A4). New paths also go into SecurityConfig. */
@PublicApi
@RequestMapping("/api/v1")
class PublicContentController {

	private final PublicContentService contents;

	PublicContentController(PublicContentService contents) {
		this.contents = contents;
	}

	@GetMapping("/regions")
	Regions regions(@RequestParam Lang locale) {
		return contents.regions(locale);
	}

	@GetMapping("/regions/{slug}")
	RegionDetail region(@RequestParam Lang locale, @PathVariable String slug) {
		return contents.region(locale, slug);
	}

	@GetMapping("/places")
	PlacePage places(@RequestParam Lang locale, @RequestParam(required = false) String region,
			@RequestParam(required = false) String category, @RequestParam(required = false) String page) {
		return contents.places(locale, region, category, page);
	}

	@GetMapping("/places/{slug}")
	PlaceDetail place(@RequestParam Lang locale, @PathVariable String slug) {
		return contents.place(locale, slug);
	}

	@GetMapping("/itineraries")
	Itineraries itineraries(@RequestParam Lang locale, @RequestParam(required = false) String days) {
		return contents.itineraries(locale, days);
	}

	@GetMapping("/itineraries/{slug}")
	ItineraryDetail itinerary(@RequestParam Lang locale, @PathVariable String slug) {
		return contents.itinerary(locale, slug);
	}

	@GetMapping("/map/features")
	FeatureCollection mapFeatures(@RequestParam Lang locale, @RequestParam(required = false) String bbox) {
		return contents.mapFeatures(locale, bbox);
	}

	@GetMapping("/services")
	Services services(@RequestParam Lang locale, @RequestParam(required = false) String region,
			@RequestParam(required = false) String locality, @RequestParam(required = false) String category,
			@RequestParam(required = false) String subtype) {
		return contents.services(locale, region, locality, category, subtype);
	}

	@GetMapping("/transport-routes")
	TransportRoutes transportRoutes(@RequestParam Lang locale, @RequestParam(required = false) String origin,
			@RequestParam(required = false) String destination) {
		return contents.transportRoutes(locale, origin, destination);
	}

	@GetMapping("/guides")
	Guides guides(@RequestParam Lang locale, @RequestParam(required = false) String topic) {
		return contents.guides(locale, topic);
	}

	@GetMapping("/guides/{slug}")
	GuideDetail guide(@RequestParam Lang locale, @PathVariable String slug) {
		return contents.guide(locale, slug);
	}

	@GetMapping("/search")
	SearchResults search(@RequestParam Lang locale, @RequestParam(required = false) String q,
			@RequestParam(required = false) String kind, @RequestParam(required = false) String region) {
		return contents.search(locale, q, kind, region);
	}

	@GetMapping("/sitemap-entries")
	Sitemap sitemap() {
		return contents.sitemap();
	}

	@GetMapping("/photo-credits")
	PhotoCredits photoCredits(@RequestParam Lang locale) {
		return contents.photoCredits(locale);
	}

	/** UC-19 A1. Relative to the address asked for, so it stays right behind any proxy. */
	@ExceptionHandler
	ResponseEntity<Void> moved(ContentMovedException ex) {
		return ResponseEntity.status(HttpStatus.MOVED_PERMANENTLY).location(URI.create(ex.slug() + "?locale=" + ex.lang())).build();
	}

}
