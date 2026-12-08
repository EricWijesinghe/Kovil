package com.kovil.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ImageResizeUrlTest {

  @Test
  void buildsCloudflareResizeUrlForAbsoluteSource() {
    assertThat(ImageResizeUrl.resize("https://cdn.example/p/1.jpg", 320))
        .isEqualTo("/cdn-cgi/image/width=320,format=auto/https://cdn.example/p/1.jpg");
  }

  @Test
  void acceptsSameZonePathButNotProtocolRelativeOrSpaces() {
    assertThat(ImageResizeUrl.resize("/images/a.png", 16))
        .isEqualTo("/cdn-cgi/image/width=16,format=auto/images/a.png");
    assertThatThrownBy(() -> ImageResizeUrl.resize("//evil.example/x.jpg", 100))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> ImageResizeUrl.resize("https://cdn.example/a b.jpg", 100))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsWidthOutsideBounds() {
    assertThatThrownBy(() -> ImageResizeUrl.resize("/a.png", 15))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> ImageResizeUrl.resize("/a.png", 2049))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsMissingSource() {
    assertThatThrownBy(() -> ImageResizeUrl.resize(null, 100))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> ImageResizeUrl.resize("http://plain.example/a.jpg", 100))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
