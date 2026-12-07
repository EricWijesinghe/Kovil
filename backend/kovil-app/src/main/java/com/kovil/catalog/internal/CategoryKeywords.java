package com.kovil.catalog.internal;

import java.util.List;
import java.util.Map;

/**
 * ko/en keyword dictionary for clothing subcategories (ADR-030 clothing-first scope). Keep keywords
 * non-overlapping: a substring hit counts, so "셔츠" alone covers "티셔츠".
 */
final class CategoryKeywords {

  static final Map<String, List<String>> BY_SLUG =
      Map.of(
          "tops",
          List.of(
              "shirt", "셔츠", "blouse", "블라우스", "sweater", "knit", "니트", "hoodie", "후드", "맨투맨",
              "상의"),
          "bottoms",
          List.of(
              "pants",
              "trousers",
              "jeans",
              "skirt",
              "shorts",
              "slacks",
              "chino",
              "바지",
              "팬츠",
              "치마",
              "스커트",
              "슬랙스",
              "하의"),
          "outer",
          List.of(
              "jacket",
              "coat",
              "padding",
              "parka",
              "cardigan",
              "blazer",
              "vest",
              "자켓",
              "재킷",
              "코트",
              "패딩",
              "점퍼",
              "야상",
              "가디건",
              "아우터"),
          "dresses",
          List.of("dress", "onepiece", "one-piece", "원피스", "드레스"),
          "shoes",
          List.of(
              "shoes", "sneaker", "boots", "sandal", "loafer", "slipper", "신발", "운동화", "스니커즈", "부츠",
              "샌들", "구두", "슬리퍼"),
          "bags",
          List.of("bag", "backpack", "tote", "wallet", "가방", "백팩", "토트", "지갑"),
          "accessories",
          List.of(
              "belt",
              "hat",
              "cap",
              "scarf",
              "socks",
              "necklace",
              "earring",
              "glasses",
              "gloves",
              "벨트",
              "모자",
              "목도리",
              "양말",
              "목걸이",
              "반지",
              "귀걸이",
              "머플러",
              "장갑",
              "액세서리"));

  private CategoryKeywords() {}
}
