package com.kovil.qna.api;

import com.kovil.qna.api.QnaDtos.AskRequest;
import com.kovil.qna.api.QnaDtos.QuestionView;
import com.kovil.qna.internal.QnaQueryService;
import com.kovil.qna.internal.QnaWriteService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Buyer questions: anonymous product feed (paged), ask, and the caller's own questions. */
@RestController
@RequestMapping("/v1")
public class QnaController {

  private static final String WRITE_AUTHORITY = "hasAuthority('" + QnaPermissions.WRITE + "')";

  private final QnaQueryService queries;
  private final QnaWriteService writes;

  public QnaController(QnaQueryService queries, QnaWriteService writes) {
    this.queries = queries;
    this.writes = writes;
  }

  @GetMapping("/products/{productId}/questions")
  @PreAuthorize("permitAll()")
  public CursorPage<QuestionView> feed(
      @PathVariable("productId") UUID productId,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return queries.publicFeed(productId, cursor, limit);
  }

  @PostMapping("/products/{productId}/questions")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(WRITE_AUTHORITY)
  public QuestionView ask(
      Authentication authentication,
      @PathVariable("productId") UUID productId,
      @Valid @RequestBody AskRequest request) {
    return writes.ask(Actor.from(authentication).userId(), productId, request);
  }

  @GetMapping("/me/product-questions")
  @PreAuthorize(WRITE_AUTHORITY)
  public CursorPage<QuestionView> mine(
      Authentication authentication,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return queries.mine(Actor.from(authentication).userId(), cursor, limit);
  }
}
