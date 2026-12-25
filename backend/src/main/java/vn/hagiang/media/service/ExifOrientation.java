package vn.hagiang.media.service;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Phones store a photo as the sensor saw it, plus a note on how to turn it.
 * ImageIO ignores that note, and it is lost when the photo is re-encoded.
 */
final class ExifOrientation {

	private static final int ORIENTATION_TAG = 0x0112;

	private ExifOrientation() {
	}

	/** 1 to 8 as in the EXIF standard; 1, meaning upright, when there is nothing usable. */
	static int of(byte[] jpeg) {
		try {
			ByteBuffer file = ByteBuffer.wrap(jpeg);
			int at = 2;
			while ((file.getShort(at) & 0xFF00) == 0xFF00) {
				int marker = file.getShort(at) & 0xFFFF;
				if (marker == 0xFFDA) {
					return 1; // pixels start here, no more headers
				}
				int length = file.getShort(at + 2) & 0xFFFF;
				if (marker == 0xFFE1 && file.getInt(at + 4) == 0x45786966) { // "Exif"
					return read(file.slice(at + 10, length - 8));
				}
				at += 2 + length;
			}
			return 1;
		}
		catch (IndexOutOfBoundsException ex) {
			return 1;
		}
	}

	private static int read(ByteBuffer tiff) {
		tiff.order(tiff.getShort(0) == 0x4949 ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
		int directory = tiff.getInt(4);
		int entries = tiff.getShort(directory) & 0xFFFF;
		for (int i = 0; i < entries; i++) {
			int entry = directory + 2 + i * 12;
			if ((tiff.getShort(entry) & 0xFFFF) == ORIENTATION_TAG) {
				int value = tiff.getShort(entry + 8);
				return value >= 1 && value <= 8 ? value : 1;
			}
		}
		return 1;
	}

}
