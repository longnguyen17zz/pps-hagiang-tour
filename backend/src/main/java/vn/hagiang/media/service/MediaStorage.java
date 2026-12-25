package vn.hagiang.media.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Photo files on disk, in folders original, web and thumb. Names come from our own
 * ids, never from the uploaded file. Originals may hold location data and are
 * kept for backup only: nothing serves them.
 */
@Component
class MediaStorage {

	private static final Logger log = LoggerFactory.getLogger(MediaStorage.class);

	private final Path root;

	MediaStorage(@Value("${media.dir}") Path root) {
		this.root = root.toAbsolutePath().normalize();
	}

	void save(UUID id, String storageKey, byte[] original, byte[] web, byte[] thumb) {
		try {
			write("original", storageKey, original);
			write("web", id + ".jpg", web);
			write("thumb", id + ".jpg", thumb);
		}
		catch (IOException ex) {
			delete(id, storageKey);
			throw new UncheckedIOException(ex);
		}
	}

	Resource open(UUID id, boolean thumb) {
		return new FileSystemResource(root.resolve(thumb ? "thumb" : "web").resolve(id + ".jpg"));
	}

	/** A file that cannot be removed only wastes space, so it is logged and nothing more. */
	void delete(UUID id, String storageKey) {
		for (Path file : new Path[] { root.resolve("original").resolve(storageKey), root.resolve("web").resolve(id + ".jpg"),
				root.resolve("thumb").resolve(id + ".jpg") }) {
			try {
				Files.deleteIfExists(file);
			}
			catch (IOException ex) {
				log.warn("Could not delete media file {}", file, ex);
			}
		}
	}

	private void write(String folder, String name, byte[] bytes) throws IOException {
		Path directory = Files.createDirectories(root.resolve(folder));
		Files.write(directory.resolve(name), bytes);
	}

}
