package com.kovil.qna.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.qna.api.QnaDtos.AskRequest;
import com.kovil.qna.api.QnaDtos.QuestionStatus;
import com.kovil.qna.api.QnaDtos.QuestionView;
import com.kovil.qna.api.QnaDtos.VisibilityRequest;
import com.kovil.qna.internal.QnaRepository.ProductRef;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Question, answer and moderation writes. Each answer notifies the asker (SERVICE category). */
@Service
public class QnaWriteService {

  static final RateRule ASK_RULE = new RateRule("qna.ask", 20, Duration.ofHours(1));

  private final QnaRepository repository;
  private final RateLimiter rateLimiter;
  private final NotifyApi notify;

  QnaWriteService(QnaRepository repository, RateLimiter rateLimiter, NotifyApi notify) {
    this.repository = repository;
    this.rateLimiter = rateLimiter;
    this.notify = notify;
  }

  @Transactional
  public QuestionView ask(long userId, UUID productPublicId, AskRequest request) {
    rateLimiter.consume(String.valueOf(userId), ASK_RULE);
    ProductRef product =
        repository.findProduct(productPublicId).orElseThrow(QnaErrors::productNotFound);
    UUID publicId = Ids.newUuidV7();
    repository.insert(publicId, product.id(), userId, request.secret(), request.body());
    return QnaViews.full(repository.findByPublicId(publicId).orElseThrow());
  }

  /** Only the seller of the product may answer; hidden or foreign questions answer 404. */
  @Transactional
  public QuestionView answer(long sellerId, UUID questionPublicId, String body) {
    QnaRow row =
        repository
            .lockByPublicId(questionPublicId)
            .filter(r -> r.sellerId() == sellerId && r.status() != QuestionStatus.HIDDEN)
            .orElseThrow(QnaErrors::notFound);
    repository.setAnswer(row.id(), sellerId, body);
    notify.enqueue(
        row.askerId(),
        NotifyCategory.SERVICE,
        TemplateKey.QNA_ANSWERED,
        Map.of("productTitle", row.productTitle()));
    return QnaViews.full(repository.findByPublicId(questionPublicId).orElseThrow());
  }

  @Transactional
  public QuestionView setVisibility(UUID questionPublicId, VisibilityRequest request) {
    QnaRow row = repository.lockByPublicId(questionPublicId).orElseThrow(QnaErrors::notFound);
    repository.setVisibility(row.id(), request.hidden(), request.note());
    return QnaViews.full(repository.findByPublicId(questionPublicId).orElseThrow());
  }
}
