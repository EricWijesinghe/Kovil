package com.kovil.notify.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.notify.internal.WebPushService;
import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.shared.security.Role;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Contract for installed-PWA web push: public key shape, subscribe validation. */
@WebMvcTest(WebPushController.class)
@Import(MethodSecurityConfig.class)
class WebPushControllerWebTest {

  private static final String JSON = "application/json";
  private static final String P256DH = "B" + "a".repeat(86);
  private static final String AUTH = "c".repeat(22);

  @Autowired private MockMvc mvc;
  @MockitoBean private WebPushService webPush;
  @MockitoBean private UserAccounts accounts;

  @Test
  @WithMockUser
  void keyIsNullWhenWebPushIsNotConfigured() throws Exception {
    when(webPush.publicKey()).thenReturn(Optional.empty());

    mvc.perform(get("/v1/web-push/key"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.publicKey").isEmpty());
  }

  @Test
  void subscribeStoresTheCallersSubscription() throws Exception {
    UUID id = UUID.randomUUID();
    when(accounts.require(id))
        .thenReturn(new UserAccount(4L, id, "Mia", "en", UserStatus.ACTIVE, Set.of(Role.CUSTOMER)));
    when(webPush.subscribe(eq(4L), any())).thenReturn(12L);

    mvc.perform(
            post("/v1/me/web-push-subscriptions")
                .with(jwt().jwt(j -> j.subject(id.toString())))
                .with(csrf())
                .contentType(JSON)
                .content(body("https://fcm.googleapis.com/fcm/send/abc", P256DH)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(12));
  }

  @Test
  void malformedKeysAreRejectedBeforeTheService() throws Exception {
    mvc.perform(
            post("/v1/me/web-push-subscriptions")
                .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString())))
                .with(csrf())
                .contentType(JSON)
                .content(body("http://fcm.googleapis.com/x", "short")))
        .andExpect(status().is4xxClientError());

    verifyNoInteractions(webPush);
  }

  private static String body(String endpoint, String p256dh) {
    return "{\"endpoint\":\""
        + endpoint
        + "\",\"keys\":{\"p256dh\":\""
        + p256dh
        + "\",\"auth\":\""
        + AUTH
        + "\"}}";
  }
}
