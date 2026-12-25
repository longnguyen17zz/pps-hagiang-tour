package vn.hagiang.media.controller;

import java.time.Duration;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import vn.hagiang.common.PublicApi;
import vn.hagiang.media.service.MediaService;

@PublicApi
@RequestMapping("/api/v1/photos")
class PublicPhotoController {

	/** Short, because a photo has to disappear soon after its rights end. */
	private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofMinutes(10)).cachePublic();

	private final MediaService media;

	PublicPhotoController(MediaService media) {
		this.media = media;
	}

	@GetMapping("/{id}")
	ResponseEntity<Resource> photo(@PathVariable UUID id) {
		return jpeg(media.publicFile(id, false));
	}

	@GetMapping("/{id}/thumb")
	ResponseEntity<Resource> thumb(@PathVariable UUID id) {
		return jpeg(media.publicFile(id, true));
	}

	private static ResponseEntity<Resource> jpeg(Resource file) {
		return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CACHE).body(file);
	}

}
