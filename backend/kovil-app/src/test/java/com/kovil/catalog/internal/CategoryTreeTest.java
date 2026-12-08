package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.CatalogDtos.Category;
import com.kovil.catalog.internal.CatalogQueryRepository.CategoryRow;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CategoryTreeTest {

  @Test
  void nestsChildrenUnderTheirParentsInSortOrder() {
    List<CategoryRow> rows =
        List.of(
            row(1L, null, "clothes", "shirt"),
            row(2L, 1L, "outer", null),
            row(3L, 2L, "coats", "cover/coats.jpg"),
            row(4L, 2L, "jackets", null),
            row(5L, null, "beauty", null));

    List<Category> roots = CatalogQueryService.tree(rows);

    assertThat(roots).extracting(Category::slug).containsExactly("clothes", "beauty");
    Category outer = roots.get(0).children().get(0);
    assertThat(outer.slug()).isEqualTo("outer");
    assertThat(outer.children()).extracting(Category::slug).containsExactly("coats", "jackets");
    assertThat(outer.children().get(0).coverImageKey()).isEqualTo("cover/coats.jpg");
  }

  @Test
  void emptyRowsGiveNoRoots() {
    assertThat(CatalogQueryService.tree(List.of())).isEmpty();
  }

  private static CategoryRow row(long id, Long parentId, String slug, String coverKey) {
    return new CategoryRow(
        id, parentId, UUID.nameUUIDFromBytes(slug.getBytes()), slug, slug, null, coverKey);
  }
}
