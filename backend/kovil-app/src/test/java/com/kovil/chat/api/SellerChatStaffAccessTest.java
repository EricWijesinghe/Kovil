package com.kovil.chat.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

/** S-04: the seller chat inbox admits the owner and staff with seller:cs:write, as the store. */
@WebMvcTest(SellerChatController.class)
@Import({MethodSecurityConfig.class, SellerAccessGuard.class})
class SellerChatStaffAccessTest {

  private static final long STORE = 55L;
  private static final long STAFF = 77L;

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerAccess access;
  @MockitoBean private com.kovil.chat.internal.ChatService service;

  @Test
  void csStaffReadsAndRepliesAsTheStore() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.ORDERS_CS);
    UUID thread = UUID.randomUUID();

    mvc.perform(get("/v1/seller/chat/threads").with(as(STAFF))).andExpect(status().isOk());
    mvc.perform(
            post("/v1/seller/chat/threads/" + thread + "/messages")
                .with(as(STAFF))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"body\":\"hi\"}"))
        .andExpect(status().isCreated());
    mvc.perform(post("/v1/seller/chat/threads/" + thread + "/read").with(as(STAFF)).with(csrf()))
        .andExpect(status().isNoContent());

    verify(service).listSellerThreads(eq(STORE), isNull());
    verify(service).sendAsSeller(eq(STORE), eq(STAFF), eq(thread), eq("hi"), any());
    verify(service).markSellerRead(STORE, thread);
  }

  @Test
  void productsStaffAndCustomersAreForbidden() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.PRODUCTS);
    SellerAccessStubs.none(access, STAFF + 1);

    mvc.perform(get("/v1/seller/chat/threads").with(as(STAFF))).andExpect(status().isForbidden());
    mvc.perform(get("/v1/seller/chat/threads").with(as(STAFF + 1, "ROLE_CUSTOMER", "chat:read")))
        .andExpect(status().isForbidden());

    verifyNoInteractions(service);
  }

  @Test
  void ownerUsesTheInboxForOwnStore() throws Exception {
    UUID thread = UUID.randomUUID();

    mvc.perform(
            get("/v1/seller/chat/threads/" + thread + "/messages").with(as(STORE, "ROLE_SELLER")))
        .andExpect(status().isOk());

    verify(service).listSellerMessages(eq(STORE), eq(thread), isNull());
  }

  private static RequestPostProcessor as(long id, String... authorities) {
    return user(String.valueOf(id)).authorities(AuthorityUtils.createAuthorityList(authorities));
  }
}
