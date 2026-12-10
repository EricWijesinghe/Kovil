package com.kovil.chat.internal;

import com.kovil.chat.api.QuickReplyDtos.CreateQuickReplyRequest;
import com.kovil.chat.api.QuickReplyDtos.QuickReplyView;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saved seller replies. Each seller sees and edits only their own list. */
@Service
public class QuickReplyService {

  /** Per-seller cap keeps the chip row usable on a phone. */
  static final int MAX_REPLIES = 20;

  static final String LIMIT_REACHED = "QUICK_REPLY_LIMIT";

  private final QuickReplyRepository repo;
  private final Clock clock;

  QuickReplyService(QuickReplyRepository repo, Clock clock) {
    this.repo = repo;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<QuickReplyView> list(long sellerId) {
    return repo.list(sellerId);
  }

  @Transactional
  public QuickReplyView add(long sellerId, CreateQuickReplyRequest request) {
    String body = request.body().trim();
    if (body.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Reply is blank");
    }
    if (repo.count(sellerId) >= MAX_REPLIES) {
      throw new ApiException(HttpStatus.CONFLICT, LIMIT_REACHED, "Up to 20 saved replies");
    }
    UUID id = Ids.newUuidV7();
    Instant now = Instant.now(clock);
    repo.insert(id, sellerId, body, now);
    return new QuickReplyView(id, body, now);
  }

  @Transactional
  public void delete(long sellerId, UUID id) {
    if (repo.delete(sellerId, id) == 0) {
      throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
    }
  }
}
