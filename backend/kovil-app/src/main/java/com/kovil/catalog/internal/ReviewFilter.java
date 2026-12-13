package com.kovil.catalog.internal;

/**
 * Admin 오늘 등록 상품 filters (prototype a-today 카테고리 전체 / 판매자 전체). A null field means "all"; a category
 * matches its whole subtree.
 */
record ReviewFilter(String categorySlug, Long sellerUserId) {

  static final ReviewFilter NONE = new ReviewFilter(null, null);
}
