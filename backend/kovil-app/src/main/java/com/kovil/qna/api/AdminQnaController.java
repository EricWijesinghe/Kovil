package com.kovil.qna.api;

import com.kovil.qna.api.QnaDtos.QuestionView;
import com.kovil.qna.api.QnaDtos.VisibilityRequest;
import com.kovil.qna.internal.QnaWriteService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Staff moderation: hide or restore a product question. Restore returns it to OPEN or ANSWERED. */
@RestController
@RequestMapping("/v1/admin/product-questions")
public class AdminQnaController {

  private static final String MODERATE_AUTHORITY =
      "hasAuthority('" + QnaPermissions.MODERATE + "')";

  private final QnaWriteService writes;

  public AdminQnaController(QnaWriteService writes) {
    this.writes = writes;
  }

  @PutMapping("/{questionId}/visibility")
  @PreAuthorize(MODERATE_AUTHORITY)
  public QuestionView visibility(
      @PathVariable("questionId") UUID questionId, @Valid @RequestBody VisibilityRequest request) {
    return writes.setVisibility(questionId, request);
  }
}
