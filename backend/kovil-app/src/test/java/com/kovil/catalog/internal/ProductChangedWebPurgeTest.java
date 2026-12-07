package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.kovil.catalog.api.ProductApproved;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ProductChangedWebPurgeTest {

  private static final UUID PRODUCT = UUID.fromString("00000000-0000-7000-8000-000000000001");

  @Test
  void unconfiguredRevalidatorSkipsWithoutCalling() {
    WebRevalidator revalidator = new WebRevalidator(RestClient.builder(), "", "");
    assertThat(revalidator.configured()).isFalse();
    new ProductChangedWebPurge(revalidator).onApproved(new ProductApproved(PRODUCT, 7L));
  }

  @Test
  void configuredRevalidatorPostsSecretAndProductId() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    WebRevalidator revalidator = new WebRevalidator(builder, "https://web.example", "s3cret");
    server
        .expect(requestTo("https://web.example/api/revalidate"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header(WebRevalidator.SECRET_HEADER, "s3cret"))
        .andExpect(jsonPath("$.productId").value(PRODUCT.toString()))
        .andRespond(withSuccess());
    revalidator.revalidateProduct(PRODUCT);
    server.verify();
  }

  @Test
  void failedPurgeIsSwallowedSoTheBusinessTransactionSurvives() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server.expect(requestTo("https://web.example/api/revalidate")).andRespond(withServerError());
    ProductChangedWebPurge listener =
        new ProductChangedWebPurge(new WebRevalidator(builder, "https://web.example", "k"));
    listener.onApproved(new ProductApproved(PRODUCT, 7L));
    server.verify();
  }
}
