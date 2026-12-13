package com.kovil.review.api;

import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.rbac.SellerAccess;
import com.kovil.rbac.SellerAccessStubs;
import com.kovil.rbac.SellerStaffRole;
import com.kovil.rbac.api.SellerAccessGuard;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** S-04: review replies need seller:cs:write; staff reply for their store. */
@WebMvcTest(SellerReviewController.class)
@Import({MethodSecurityConfig.class, SellerAccessGuard.class})
class SellerReviewStaffAccessTest {

  private static final long STORE = 55L;
  private static final long STAFF = 77L;

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerAccess access;
  @MockitoBean private com.kovil.review.internal.ReviewReplyService service;

  @Test
  void csStaffRepliesForTheStoreAndProductsStaffCannot() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.ORDERS_CS);
    SellerAccessStubs.staff(access, STAFF + 1, STORE, SellerStaffRole.PRODUCTS);
    UUID review = UUID.randomUUID();

    mvc.perform(reply(review).with(as(STAFF + 1))).andExpect(status().isForbidden());
    mvc.perform(reply(review).with(as(STAFF))).andExpect(status().isOk());

    verify(service).reply(STORE, review, "thanks");
  }

  private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder reply(
      UUID review) {
    return put("/v1/seller/reviews/" + review + "/reply")
        .with(csrf())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"body\":\"thanks\"}");
  }

  private static RequestPostProcessor as(long id, String... authorities) {
    return user(String.valueOf(id)).authorities(AuthorityUtils.createAuthorityList(authorities));
  }
}
