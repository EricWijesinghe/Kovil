package com.kovil.media.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class ImageTranscoderTest {

  private final ImageTranscoder transcoder = new ImageTranscoder();

  @Test
  void scaleFitsBoundingBoxWithoutUpscaling() {
    BufferedImage wide = new BufferedImage(3200, 1600, BufferedImage.TYPE_INT_RGB);
    BufferedImage small = new BufferedImage(100, 50, BufferedImage.TYPE_INT_RGB);
    assertThat(ImageTranscoder.scale(wide, 320).getWidth()).isEqualTo(320);
    assertThat(ImageTranscoder.scale(wide, 320).getHeight()).isEqualTo(160);
    assertThat(ImageTranscoder.scale(small, 1600).getWidth()).isEqualTo(100);
  }

  @Test
  void transcodesPngToWebpVariantsAndReportsSourceSize() throws IOException {
    byte[] png = png(2000, 1000);
    ImageTranscoder.Encoded out = transcoder.transcode(png, List.of(ImageVariant.values()));
    assertThat(out.width()).isEqualTo(2000);
    assertThat(out.height()).isEqualTo(1000);
    assertThat(out.variants()).hasSize(3);
    byte[] thumb = out.variants().get(ImageVariant.THUMBNAIL);
    assertThat(new String(thumb, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("RIFF");
    assertThat(new String(thumb, 8, 4, StandardCharsets.US_ASCII)).isEqualTo("WEBP");
  }

  @Test
  void corruptBytesFailWithIoException() {
    byte[] garbage = "not an image at all".getBytes(StandardCharsets.US_ASCII);
    assertThatThrownBy(() -> transcoder.transcode(garbage, List.of(ImageVariant.LARGE)))
        .isInstanceOf(IOException.class);
  }

  private static byte[] png(int width, int height) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", out);
    return out.toByteArray();
  }
}
