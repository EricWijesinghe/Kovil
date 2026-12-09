package com.kovil.catalog.internal;

import com.kovil.bundle.api.BundleApi;
import com.kovil.catalog.api.CatalogDtos.Category;
import com.kovil.catalog.api.NewcomerDtos.NeedDetail;
import com.kovil.catalog.api.NewcomerDtos.NeedList;
import com.kovil.catalog.api.NewcomerDtos.NeedSummary;
import com.kovil.catalog.internal.NewcomerRepository.CategoryRow;
import com.kovil.catalog.internal.NewcomerRepository.NeedRow;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Needs-based newcomer hub: a need lists its categories and its LIVE bundles. */
@Service
public class NewcomerService {

  private final NewcomerRepository repo;
  private final BundleApi bundles;

  public NewcomerService(NewcomerRepository repo, BundleApi bundles) {
    this.repo = repo;
    this.bundles = bundles;
  }

  @Transactional(readOnly = true)
  public NeedList needs(String lang) {
    List<NeedSummary> items =
        repo.needs().stream()
            .map(row -> new NeedSummary(row.slug(), pick(lang, row.nameEn(), row.nameKo())))
            .toList();
    return new NeedList(items);
  }

  @Transactional(readOnly = true)
  public NeedDetail need(String slug, String lang) {
    NeedRow need = repo.need(slug).orElseThrow(CatalogErrors::notFound);
    List<Category> categories =
        repo.categoriesFor(slug).stream().map(row -> category(row, lang)).toList();
    return new NeedDetail(
        need.slug(),
        pick(lang, need.nameEn(), need.nameKo()),
        categories,
        bundles.liveByNeed(slug));
  }

  private static Category category(CategoryRow row, String lang) {
    return new Category(
        row.id(),
        row.slug(),
        pick(lang, row.nameEn(), row.nameKo()),
        row.icon(),
        null,
        null,
        List.of());
  }

  static String pick(String lang, String en, String ko) {
    return "ko".equals(lang) ? ko : en;
  }
}
