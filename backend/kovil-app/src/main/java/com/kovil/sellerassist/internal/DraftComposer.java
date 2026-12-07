package com.kovil.sellerassist.internal;

import com.kovil.sellerassist.api.SellerAssistDtos.ListingDraftRequest;
import com.kovil.sellerassist.api.SellerAssistDtos.LocalizedText;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Builds the four locale drafts from seller attributes and photo alt text. Labels are localized;
 * product wording is the seller's own, so the seller edits translations before submit.
 */
final class DraftComposer {

  private static final String SEPARATOR = " ";
  private static final List<Labels> LABELS =
      List.of(
          new Labels("ko", "브랜드", "소재", "색상", "사이즈", "상태", "사진"),
          new Labels("en", "Brand", "Material", "Color", "Size", "Condition", "Photos"),
          new Labels("zh", "品牌", "材质", "颜色", "尺码", "成色", "照片"),
          new Labels("vi", "Thương hiệu", "Chất liệu", "Màu sắc", "Kích cỡ", "Tình trạng", "Ảnh"));

  private DraftComposer() {}

  record Labels(
      String locale,
      String brand,
      String material,
      String color,
      String size,
      String condition,
      String photos) {}

  static List<LocalizedText> compose(ListingDraftRequest request) {
    String title = titleOf(request);
    return LABELS.stream()
        .map(labels -> new LocalizedText(labels.locale(), title, description(labels, request)))
        .toList();
  }

  private static String titleOf(ListingDraftRequest request) {
    return List.of(nullToEmpty(request.brand()), request.productName()).stream()
        .map(String::trim)
        .filter(value -> !value.isEmpty())
        .collect(Collectors.joining(SEPARATOR));
  }

  private static String description(Labels labels, ListingDraftRequest request) {
    List<String> lines = new ArrayList<>();
    addLine(lines, labels.brand(), request.brand());
    addLine(lines, labels.material(), request.material());
    addLine(lines, labels.color(), request.color());
    addLine(lines, labels.size(), request.size());
    addLine(lines, labels.condition(), request.condition());
    List<String> photos = request.photoAltTexts() == null ? List.of() : request.photoAltTexts();
    String alt =
        photos.stream()
            .map(String::trim)
            .filter(v -> !v.isEmpty())
            .collect(Collectors.joining("; "));
    addLine(lines, labels.photos(), alt);
    return String.join("\n", lines);
  }

  private static void addLine(List<String> lines, String label, String value) {
    String trimmed = nullToEmpty(value).trim();
    if (!trimmed.isEmpty()) {
      lines.add(label + ": " + trimmed);
    }
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
