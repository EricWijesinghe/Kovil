package com.kovil.catalog.internal;

import com.kovil.catalog.api.NewcomerDtos.AttributeSchema;
import com.kovil.catalog.api.NewcomerDtos.AttributeSet;
import com.kovil.catalog.api.NewcomerDtos.AttributeSpecDto;
import com.kovil.catalog.internal.NewcomerRepository.OwnedProduct;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/** Category attribute schemas and seller writes of validated product attributes. */
@Service
public class NewcomerAttributeService {

  private final NewcomerRepository repo;
  private final ObjectMapper json;

  public NewcomerAttributeService(NewcomerRepository repo, ObjectMapper json) {
    this.repo = repo;
    this.json = json;
  }

  @Transactional(readOnly = true)
  public AttributeSchema schema(String categorySlug) {
    long categoryId = repo.categoryIdBySlug(categorySlug).orElseThrow(CatalogErrors::notFound);
    List<AttributeSpecDto> specs =
        repo.schemaFor(categoryId).stream().map(NewcomerAttributeService::toDto).toList();
    return new AttributeSchema(categorySlug, specs);
  }

  /** Replaces the product's attributes after validating them against its category schema. */
  @Transactional
  public AttributeSet save(long sellerId, UUID productPublicId, Map<String, Object> body) {
    OwnedProduct product =
        repo.ownedProduct(productPublicId, sellerId).orElseThrow(CatalogErrors::notFound);
    Map<String, Object> validated =
        AttributeValidator.validate(repo.schemaFor(product.categoryId()), body);
    repo.saveAttributes(product.id(), toJson(validated));
    return new AttributeSet(validated);
  }

  private String toJson(Map<String, Object> value) {
    try {
      return json.writeValueAsString(value);
    } catch (JacksonException e) {
      throw new IllegalStateException("attribute serialization failed", e);
    }
  }

  private static AttributeSpecDto toDto(AttributeSpec s) {
    return new AttributeSpecDto(
        s.key(),
        s.valueType(),
        s.enumValues(),
        s.required(),
        s.legalBasis(),
        Map.of("en", s.labelEn(), "ko", s.labelKo()));
  }
}
