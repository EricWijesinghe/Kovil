package com.kovil.qna.api;

import static com.kovil.shared.security.Permissions.SELLER_CS_WRITE;

import com.kovil.qna.api.QnaDtos.AnswerRequest;
import com.kovil.qna.api.QnaDtos.QuestionView;
import com.kovil.qna.internal.QnaQueryService;
import com.kovil.qna.internal.QnaWriteService;
import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.rbac.api.SellerStaffGuards;
import com.kovil.shared.web.CursorPage;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Seller inbox and answers, limited to products the caller sells. Other sellers get 404. */
@RestController
@RequestMapping("/v1/seller/product-questions")
public class SellerQnaController {

  private static final String ANSWER_AUTHORITY =
      "hasAuthority('" + QnaPermissions.SELLER_ANSWER + "') or " + SellerStaffGuards.CS;

  private final QnaQueryService queries;
  private final QnaWriteService writes;
  private final SellerAccessGuard guard;

  public SellerQnaController(
      QnaQueryService queries, QnaWriteService writes, SellerAccessGuard guard) {
    this.queries = queries;
    this.writes = writes;
    this.guard = guard;
  }

  @GetMapping
  @PreAuthorize(ANSWER_AUTHORITY)
  public CursorPage<QuestionView> inbox(
      Authentication authentication,
      @RequestParam(defaultValue = "false") boolean unansweredOnly,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return queries.sellerInbox(
        guard.actingSeller(authentication, SELLER_CS_WRITE), unansweredOnly, cursor, limit);
  }

  @PutMapping("/{questionId}/answer")
  @PreAuthorize(ANSWER_AUTHORITY)
  public QuestionView answer(
      Authentication authentication,
      @PathVariable("questionId") UUID questionId,
      @Valid @RequestBody AnswerRequest request) {
    return writes.answer(
        guard.actingSeller(authentication, SELLER_CS_WRITE), questionId, request.body());
  }
}
