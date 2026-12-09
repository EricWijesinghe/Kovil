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

/** English copy (fallback locale). */
final class EmailCopyEn {

  private EmailCopyEn() {}

  static LocaleCopy copy() {
    Map<EmailTemplateKey, EmailCopy> t =
        Map.ofEntries(
            Map.entry(
                SIGNUP_OTP,
                EmailCopy.of(
                    "[KOVIL] Verification code",
                    "Your verification code",
                    "Your code is {code}.",
                    "Enter it within {minutes} minutes. If you did not request this, ignore this email.")),
            Map.entry(
                ORDER_PLACED, EmailCopy.of("Order received", "Order received", "Order {orderNo}")),
            Map.entry(
                PAYMENT_CONFIRMED,
                EmailCopy.of(
                    "Payment confirmed",
                    "Payment confirmed",
                    "We received {amount} KRW for order {orderNo}.")),
            Map.entry(
                ORDER_RECEIPT,
                EmailCopy.of(
                    "Payment receipt",
                    "Payment receipt",
                    "Receipt for order {orderNo}: {amount} KRW paid by {method}. Charged in KRW, so your card may show a converted amount.")),
            Map.entry(
                VIRTUAL_ACCOUNT_ISSUED,
                EmailCopy.of(
                    "Virtual account issued",
                    "Deposit details",
                    "Order {orderNo}, amount {amount} KRW",
                    "{bank} {account}",
                    "Please deposit by {dueAt}.")),
            Map.entry(
                ORDER_SHIPPED,
                EmailCopy.of(
                    "Your order has shipped",
                    "Your order has shipped",
                    "Order {orderNo}, tracking {trackingNo}")),
            Map.entry(
                ORDER_DELIVERED,
                EmailCopy.of(
                    "Your order was delivered",
                    "Your order was delivered",
                    "Order {orderNo} has been delivered.")),
            Map.entry(
                RETURN_UPDATE,
                EmailCopy.of(
                    "Your return was updated", "Return update", "Return {returnNo}: {status}")),
            Map.entry(
                PAYOUT_SENT,
                EmailCopy.of(
                    "Your payout was sent",
                    "Payout sent",
                    "Your payout of {payoutAmount} KRW for {period} has been sent.")),
            Map.entry(
                ACCOUNT_DELETION,
                EmailCopy.of(
                    "Account deletion requested",
                    "Account deletion",
                    "Your account and personal data will be deleted on {deletionDate}.",
                    "You can cancel until then. If you did not request this, contact support.")),
            Map.entry(MARKETING_NOTICE, EmailCopy.of("[Ad] {headline}", "{headline}", "{body}")));
    return new LocaleCopy(t, "This is an automated KOVIL email.", "Unsubscribe");
  }
}
