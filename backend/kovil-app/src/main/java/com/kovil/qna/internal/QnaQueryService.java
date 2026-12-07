package com.kovil.qna.internal;

import com.kovil.qna.api.QnaDtos.QuestionView;
import com.kovil.qna.internal.QnaRepository.ProductRef;
import com.kovil.shared.web.CursorCodec;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import com.kovil.shared.web.RequestParams;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Paged reads: public product feed, the asker's own list, and the seller inbox. */
@Service
public class QnaQueryService {

  private final QnaRepository repository;

  QnaQueryService(QnaRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public CursorPage<QuestionView> publicFeed(UUID productPublicId, String cursor, Integer limit) {
    ProductRef product =
        repository.findProduct(productPublicId).orElseThrow(QnaErrors::productNotFound);
    return page(
        repository.listPublic(product.id(), afterId(cursor), Limit.clamp(limit) + 1),
        Limit.clamp(limit),
        QnaViews::publicView);
  }

  @Transactional(readOnly = true)
  public CursorPage<QuestionView> mine(long userId, String cursor, Integer limit) {
    return page(
        repository.listByAsker(userId, afterId(cursor), Limit.clamp(limit) + 1),
        Limit.clamp(limit),
        QnaViews::full);
  }

  @Transactional(readOnly = true)
  public CursorPage<QuestionView> sellerInbox(
      long sellerId, boolean unansweredOnly, String cursor, Integer limit) {
    return page(
        repository.listForSeller(sellerId, unansweredOnly, afterId(cursor), Limit.clamp(limit) + 1),
        Limit.clamp(limit),
        QnaViews::full);
  }

  private static CursorPage<QuestionView> page(
      List<QnaRow> fetched, int size, Function<QnaRow, QuestionView> view) {
    CursorPage<QnaRow> page = CursorPage.of(fetched, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(page.items().stream().map(view).toList(), page.nextCursor());
  }

  static long afterId(String cursor) {
    Long decoded = RequestParams.longCursor(CursorCodec.decode(cursor));
    return decoded == null ? Long.MAX_VALUE : decoded;
  }
}
