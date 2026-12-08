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

/** Simplified Chinese copy. */
final class EmailCopyZhHans {

  private EmailCopyZhHans() {}

  static LocaleCopy copy() {
    Map<EmailTemplateKey, EmailCopy> t =
        Map.ofEntries(
            Map.entry(
                SIGNUP_OTP,
                EmailCopy.of(
                    "[KOVIL] 验证码", "验证码", "您的验证码是 {code}。", "请在 {minutes} 分钟内输入。如非本人操作，请忽略此邮件。")),
            Map.entry(ORDER_PLACED, EmailCopy.of("订单已接收", "订单已接收", "订单号 {orderNo}")),
            Map.entry(
                PAYMENT_CONFIRMED,
                EmailCopy.of("付款已完成", "付款已完成", "我们已收到订单 {orderNo} 的 {amount} 韩元付款。")),
            Map.entry(
                ORDER_RECEIPT,
                EmailCopy.of("付款收据", "付款收据", "订单 {orderNo} 的收据，已支付 {amount} 韩元。")),
            Map.entry(
                VIRTUAL_ACCOUNT_ISSUED,
                EmailCopy.of(
                    "已发放虚拟账户",
                    "入账信息",
                    "订单 {orderNo}，金额 {amount} 韩元",
                    "{bank} {account}",
                    "请于 {dueAt} 前完成汇款。")),
            Map.entry(
                ORDER_SHIPPED, EmailCopy.of("商品已发货", "商品已发货", "订单 {orderNo}，运单号 {trackingNo}")),
            Map.entry(ORDER_DELIVERED, EmailCopy.of("商品已送达", "商品已送达", "订单 {orderNo} 已送达。")),
            Map.entry(RETURN_UPDATE, EmailCopy.of("退货进度已更新", "退货进度", "退货单 {returnNo}：{status}")),
            Map.entry(
                PAYOUT_SENT,
                EmailCopy.of("结算款已汇出", "结算款已汇出", "{period} 的结算款 {payoutAmount} 韩元已汇出。")),
            Map.entry(
                ACCOUNT_DELETION,
                EmailCopy.of(
                    "已收到注销申请", "注销申请", "您的账户与个人信息将于 {deletionDate} 删除。", "在此之前可以撤销。如非本人申请，请联系客服。")),
            Map.entry(MARKETING_NOTICE, EmailCopy.of("[广告] {headline}", "{headline}", "{body}")));
    return new LocaleCopy(t, "这是 KOVIL 自动发送的邮件。", "退订");
  }
}
