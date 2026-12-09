package com.kovil.notify.internal;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.kovil.chat.api.ChatEvents.AdminJoinedChat;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.seller.api.SellerPenaltyEvents.SellerCommissionNoticed;
import com.kovil.seller.api.SellerPenaltyEvents.SellerWarningIssued;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NoticeListenersTest {

  private static final UUID ID = UUID.fromString("0190a000-0000-7000-8000-000000000020");
  private static final Instant AT = Instant.parse("2027-01-05T03:00:00Z");

  @Test
  void adminJoinedTellsTheSeller() {
    NotifyApi notify = mock(NotifyApi.class);

    new AdminJoinedChatListener(notify).on(new AdminJoinedChat(ID, 7L, 99L, AT));

    verify(notify)
        .enqueue(
            eq(7L),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.SELLER_ADMIN_JOINED),
            eq(Map.of("threadId", ID.toString())));
  }

  @Test
  void warningTellsTheSellerTheCumulativeCount() {
    NotifyApi notify = mock(NotifyApi.class);

    new SellerPenaltyNoticeListener(notify).onWarning(new SellerWarningIssued(7L, 2, AT));

    verify(notify)
        .enqueue(
            eq(7L),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.SELLER_WARNING),
            eq(Map.of("warningCount", "2")));
  }

  @Test
  void commissionNoticeGoesToEverySellerWithTheKstEffectiveDate() {
    NotifyApi notify = mock(NotifyApi.class);
    // 2027-02-04 15:00 UTC is 2027-02-05 00:00 KST.
    Instant effective = Instant.parse("2027-02-04T15:00:00Z");

    new SellerPenaltyNoticeListener(notify)
        .onCommission(
            new SellerCommissionNoticed(ID, new BigDecimal("12.50"), effective, List.of(3L, 9L)));

    Map<String, String> copy = Map.of("rate", "12.5", "effectiveDate", "2027-02-05");
    verify(notify)
        .enqueue(
            eq(3L), eq(NotifyCategory.SERVICE), eq(TemplateKey.SELLER_COMMISSION_NOTICE), eq(copy));
    verify(notify)
        .enqueue(
            eq(9L), eq(NotifyCategory.SERVICE), eq(TemplateKey.SELLER_COMMISSION_NOTICE), eq(copy));
  }

  @Test
  void replyOverdueTellsTheSeller() {
    NotifyApi notify = mock(NotifyApi.class);

    new ReplyOverdueListener(notify)
        .on(new com.kovil.chat.api.ChatEvents.ReplyDeadlineBreached(ID, 7L, AT));

    verify(notify)
        .enqueue(
            eq(7L),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.SELLER_REPLY_OVERDUE),
            eq(Map.of("threadId", ID.toString())));
  }
}
