package vn.hagiang.media.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

import org.springframework.stereotype.Component;

import vn.hagiang.cms.domain.CmsRuleException;

/**
 * UC-24 A1: tells a real photo from a renamed file by decoding it, and makes the
 * copies that are shown. The copies are drawn from pixels only, so location and
 * camera data of the original never reach them.
 */
@Component
class ImageProcessor {

	private static final int WEB_SIZE = 2048;

	private static final int THUMB_SIZE = 480;

	/** A small file can claim a huge picture; checked before any pixel is decoded. */
	private static final long MAX_PIXELS = 65_000_000;

	/** What one decoded picture may take. Enough for an 8 bit photo of MAX_PIXELS; others are read in lower resolution. */
	private static final long MAX_DECODED_BYTES = 200_000_000;

	private static final String UNREADABLE = "File không phải ảnh JPEG hoặc PNG đọc được.";

	/** Width and height are those of the upright original. */
	record Processed(String extension, String mime, int width, int height, byte[] web, byte[] thumb) {
	}

	/** Takes up to a few hundred megabytes; the caller limits how many run at once. */
	Processed process(byte[] file) {
		try (ImageInputStream in = new MemoryCacheImageInputStream(new ByteArrayInputStream(file))) {
			Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
			if (!readers.hasNext()) {
				throw new CmsRuleException(UNREADABLE);
			}
			ImageReader reader = readers.next();
			try {
				String format = reader.getFormatName();
				boolean jpeg = "JPEG".equalsIgnoreCase(format);
				if (!jpeg && !"png".equalsIgnoreCase(format)) {
					throw new CmsRuleException(UNREADABLE);
				}
				reader.setInput(in, true, true);
				int width = reader.getWidth(0);
				int height = reader.getHeight(0);
				if ((long) width * height > MAX_PIXELS) {
					throw new CmsRuleException("Ảnh quá lớn, tối đa 65 triệu điểm ảnh.");
				}
				int orientation = jpeg ? ExifOrientation.of(file) : 1;
				BufferedImage web = turn(shrink(read(reader, jpeg, (long) width * height), WEB_SIZE), orientation);
				boolean sideways = orientation >= 5;
				return new Processed(jpeg ? "jpg" : "png", jpeg ? "image/jpeg" : "image/png", sideways ? height : width,
						sideways ? width : height, encode(web), encode(shrink(web, THUMB_SIZE)));
			}
			finally {
				reader.dispose();
			}
		}
		catch (CmsRuleException ex) {
			throw ex;
		}
		catch (IOException | RuntimeException ex) {
			// Broken files make the decoder fail in many ways, and all of them mean the same here.
			throw new CmsRuleException(UNREADABLE);
		}
	}

	private static BufferedImage read(ImageReader reader, boolean jpeg, long pixels) throws IOException {
		int bits = jpeg ? 24 : reader.getRawImageType(0).getColorModel().getPixelSize();
		int step = (int) Math.ceil(Math.sqrt((double) pixels * bits / 8 / MAX_DECODED_BYTES));
		ImageReadParam param = reader.getDefaultReadParam();
		param.setSourceSubsampling(step, step, 0, 0);
		return reader.read(0, param);
	}

	/** Halves repeatedly before the last step; one big step would skip pixels and look jagged. */
	private static BufferedImage shrink(BufferedImage image, int longestSide) {
		BufferedImage current = image;
		while (true) {
			int longest = Math.max(current.getWidth(), current.getHeight());
			double scale = Math.min(1, Math.max(0.5, (double) longestSide / longest));
			int width = Math.max(1, (int) Math.round(current.getWidth() * scale));
			int height = Math.max(1, (int) Math.round(current.getHeight() * scale));
			BufferedImage next = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
			Graphics2D g = next.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g.drawImage(current, 0, 0, width, height, Color.WHITE, null);
			g.dispose();
			current = next;
			if (Math.max(width, height) <= longestSide) {
				return current;
			}
		}
	}

	private static BufferedImage turn(BufferedImage image, int orientation) {
		int w = image.getWidth();
		int h = image.getHeight();
		// Where the point (x, y) goes: x' = m00 x + m01 y + m02, y' = m10 x + m11 y + m12, in the order m00 m10 m01 m11 m02 m12.
		AffineTransform move = switch (orientation) {
			case 2 -> new AffineTransform(-1, 0, 0, 1, w, 0);
			case 3 -> new AffineTransform(-1, 0, 0, -1, w, h);
			case 4 -> new AffineTransform(1, 0, 0, -1, 0, h);
			case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
			case 6 -> new AffineTransform(0, 1, -1, 0, h, 0);
			case 7 -> new AffineTransform(0, -1, -1, 0, h, w);
			case 8 -> new AffineTransform(0, -1, 1, 0, 0, w);
			default -> null;
		};
		if (move == null) {
			return image;
		}
		boolean sideways = orientation >= 5;
		BufferedImage turned = new BufferedImage(sideways ? h : w, sideways ? w : h, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = turned.createGraphics();
		g.drawImage(image, move, null);
		g.dispose();
		return turned;
	}

	private static byte[] encode(BufferedImage image) throws IOException {
		ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
		try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
				MemoryCacheImageOutputStream out = new MemoryCacheImageOutputStream(bytes)) {
			ImageWriteParam param = writer.getDefaultWriteParam();
			param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			param.setCompressionQuality(0.85f);
			writer.setOutput(out);
			writer.write(null, new IIOImage(image, null, null), param);
			out.flush();
			return bytes.toByteArray();
		}
		finally {
			writer.dispose();
		}
	}

}
