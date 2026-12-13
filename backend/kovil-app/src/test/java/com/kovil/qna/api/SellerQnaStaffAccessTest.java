package com.kovil.qna.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

/** S-04: product Q&amp;A answers need seller:cs:write; staff answer for their store. */
@WebMvcTest(SellerQnaController.class)
@Import({MethodSecurityConfig.class, SellerAccessGuard.class})
class SellerQnaStaffAccessTest {

  private static final long STORE = 55L;
  private static final long STAFF = 77L;

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerAccess access;
  @MockitoBean private com.kovil.qna.internal.QnaQueryService queries;
  @MockitoBean private com.kovil.qna.internal.QnaWriteService writes;

  @Test
  void csStaffAnswersForTheStore() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.ORDERS_CS);
    UUID question = UUID.randomUUID();

    mvc.perform(get("/v1/seller/product-questions").with(as(STAFF))).andExpect(status().isOk());
    mvc.perform(
            put("/v1/seller/product-questions/" + question + "/answer")
                .with(as(STAFF))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"body\":\"in stock\"}"))
        .andExpect(status().isOk());

    verify(queries).sellerInbox(eq(STORE), anyBoolean(), any(), any());
    verify(writes).answer(STORE, question, "in stock");
  }

  @Test
  void productsStaffIsForbidden() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.PRODUCTS);

    mvc.perform(get("/v1/seller/product-questions").with(as(STAFF)))
        .andExpect(status().isForbidden());

    verifyNoInteractions(queries, writes);
  }

  private static RequestPostProcessor as(long id, String... authorities) {
    return user(String.valueOf(id)).authorities(AuthorityUtils.createAuthorityList(authorities));
  }
}
