package com.kovil.community.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.community.internal.CommunityService;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CommunityController.class)
@WithMockUser(username = "7", authorities = CommunityPermissions.WRITE)
class CommunityControllerWebTest {

  @Autowired private MockMvc mvc;

  @MockitoBean private CommunityService service;

  @Test
  void editByNonAuthorIsForbidden() throws Exception {
    UUID post = UUID.randomUUID();
    doThrow(new ApiException(HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "Not the author"))
        .when(service)
        .editPost(eq(7L), eq(post), any());

    mvc.perform(
            patch("/v1/community/posts/" + post)
                .with(csrf())
                .contentType("application/json")
                .content("{\"body\":\"changed\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void deleteByAuthorReturnsNoContent() throws Exception {
    UUID post = UUID.randomUUID();

    mvc.perform(delete("/v1/community/posts/" + post).with(csrf()))
        .andExpect(status().isNoContent());

    verify(service).deletePost(7L, post);
  }
}
