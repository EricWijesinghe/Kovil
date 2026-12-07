package com.kovil.media.internal;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import org.springframework.stereotype.Component;

/**
 * Decodes, scales and re-encodes to WebP. Every output is drawn onto a fresh ARGB canvas, so EXIF,
 * GPS and other metadata are dropped by construction. shortcut: EXIF orientation is not applied
 * before the strip, so rotated phone photos stay rotated; upgrade with an EXIF parser.
 */
@Component
class ImageTranscoder {

  static final long MAX_PIXELS = 25_000_000L;
  private static final String WEBP_MIME = "image/webp";

  record Encoded(int width, int height, Map<ImageVariant, byte[]> variants) {}

  Encoded transcode(byte[] source, List<ImageVariant> variants) throws IOException {
    BufferedImage decoded = decode(source);
    Map<ImageVariant, byte[]> out = new EnumMap<>(ImageVariant.class);
    for (ImageVariant variant : variants) {
      out.put(variant, encodeWebp(scale(decoded, variant.maxEdge())));
    }
    return new Encoded(decoded.getWidth(), decoded.getHeight(), out);
  }

  /** Checks dimensions from the header before the full decode, to stop decompression bombs. */
  private static BufferedImage decode(byte[] source) throws IOException {
    try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(source))) {
      Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
      if (!readers.hasNext()) {
        throw new IOException("no decoder for image");
      }
      ImageReader reader = readers.next();
      try {
        reader.setInput(in);
        long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
        if (pixels <= 0 || pixels > MAX_PIXELS) {
          throw new IOException("image dimensions out of range");
        }
        return reader.read(0);
      } finally {
        reader.dispose();
      }
    }
  }

  /** Never upscales. Always returns a new ARGB image, which is what strips metadata. */
  static BufferedImage scale(BufferedImage src, int maxEdge) {
    double ratio = Math.min(1.0, (double) maxEdge / Math.max(src.getWidth(), src.getHeight()));
    int width = Math.max(1, (int) Math.round(src.getWidth() * ratio));
    int height = Math.max(1, (int) Math.round(src.getHeight() * ratio));
    BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = out.createGraphics();
    try {
      g.setRenderingHint(
          RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      g.drawImage(src, 0, 0, width, height, null);
    } finally {
      g.dispose();
    }
    return out;
  }

  static byte[] encodeWebp(BufferedImage image) throws IOException {
    Iterator<ImageWriter> writers = ImageIO.getImageWritersByMIMEType(WEBP_MIME);
    if (!writers.hasNext()) {
      throw new IllegalStateException("WebP ImageIO writer not on classpath");
    }
    ImageWriter writer = writers.next();
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ImageOutputStream out = ImageIO.createImageOutputStream(bytes)) {
      writer.setOutput(out);
      writer.write(null, new IIOImage(image, null, null), null);
    } finally {
      writer.dispose();
    }
    return bytes.toByteArray();
  }
}
