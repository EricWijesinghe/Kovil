package com.kovil.notify.internal.email;

import static com.kovil.notify.api.EmailTemplateKey.ACCOUNT_DELETION;
import static com.kovil.notify.api.EmailTemplateKey.MARKETING_NOTICE;
import static com.kovil.notify.api.EmailTemplateKey.ORDER_DELIVERED;
import static com.kovil.notify.api.EmailTemplateKey.ORDER_PLACED;
import static com.kovil.notify.api.EmailTemplateKey.ORDER_RECEIPT;
import static com.kovil.notify.api.EmailTemplateKey.ORDER_SHIPPED;
import static com.kovil.notify.api.EmailTemplateKey.PAYMENT_CONFIRMED;
import static com.kovil.notify.api.EmailTemplateKey.PAYOUT_SENT;
import static com.kovil.notify.api.EmailTemplateKey.RETURN_UPDATE;
import static com.kovil.notify.api.EmailTemplateKey.SIGNUP_OTP;
import static com.kovil.notify.api.EmailTemplateKey.VIRTUAL_ACCOUNT_ISSUED;

import com.kovil.notify.api.EmailTemplateKey;
import java.util.Map;

/** Korean copy (primary locale). */
final class EmailCopyKo {

  private EmailCopyKo() {}

  static LocaleCopy copy() {
    Map<EmailTemplateKey, EmailCopy> t =
        Map.ofEntries(
            Map.entry(
                SIGNUP_OTP,
                EmailCopy.of(
                    "[KOVIL] 인증번호",
                    "인증번호 안내",
                    "인증번호는 {code} 입니다.",
                    "{minutes}분 안에 입력해 주세요. 본인이 요청하지 않았다면 이 메일을 무시하세요.")),
            Map.entry(ORDER_PLACED, EmailCopy.of("주문이 접수되었습니다", "주문이 접수되었습니다", "주문번호 {orderNo}")),
            Map.entry(
                PAYMENT_CONFIRMED,
                EmailCopy.of(
                    "결제가 완료되었습니다", "결제가 완료되었습니다", "주문 {orderNo}의 결제 금액 {amount}원이 확인되었습니다.")),
            Map.entry(
                ORDER_RECEIPT,
                EmailCopy.of(
                    "결제 영수증",
                    "결제 영수증",
                    "주문 {orderNo} 결제 영수증입니다. 결제 금액 {amount}원 ({method}). 원화로 청구되므로 카드 명세서 금액은 환율에 따라 다를 수 있습니다.")),
            Map.entry(
                VIRTUAL_ACCOUNT_ISSUED,
                EmailCopy.of(
                    "가상계좌가 발급되었습니다",
                    "입금 계좌 안내",
                    "주문 {orderNo}, 금액 {amount}원",
                    "{bank} {account}",
                    "입금 기한 {dueAt}까지 입금해 주세요.")),
            Map.entry(
                ORDER_SHIPPED,
                EmailCopy.of("상품이 발송되었습니다", "상품이 발송되었습니다", "주문 {orderNo}, 운송장 {trackingNo}")),
            Map.entry(
                ORDER_DELIVERED,
                EmailCopy.of("배송이 완료되었습니다", "배송이 완료되었습니다", "주문 {orderNo}의 배송이 완료되었습니다.")),
            Map.entry(
                RETURN_UPDATE,
                EmailCopy.of("반품 진행 상황이 변경되었습니다", "반품 진행 상황", "반품 {returnNo}: {status}")),
            Map.entry(
                PAYOUT_SENT,
                EmailCopy.of("정산금이 송금되었습니다", "정산금 송금 완료", "{period} 정산금 {payoutAmount}원을 송금했습니다.")),
            Map.entry(
                ACCOUNT_DELETION,
                EmailCopy.of(
                    "회원 탈퇴가 접수되었습니다",
                    "회원 탈퇴 접수",
                    "{deletionDate}에 계정과 개인정보가 삭제됩니다.",
                    "삭제 전까지 철회할 수 있습니다. 본인이 요청하지 않았다면 고객센터로 문의해 주세요.")),
            Map.entry(MARKETING_NOTICE, EmailCopy.of("[광고] {headline}", "{headline}", "{body}")));
    return new LocaleCopy(t, "KOVIL 자동 발송 메일입니다.", "수신거부");
  }
}
