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

/** Vietnamese copy. */
final class EmailCopyVi {

  private EmailCopyVi() {}

  static LocaleCopy copy() {
    Map<EmailTemplateKey, EmailCopy> t =
        Map.ofEntries(
            Map.entry(
                SIGNUP_OTP,
                EmailCopy.of(
                    "[KOVIL] Mã xác minh",
                    "Mã xác minh của bạn",
                    "Mã của bạn là {code}.",
                    "Vui lòng nhập trong {minutes} phút. Nếu bạn không yêu cầu, hãy bỏ qua email này.")),
            Map.entry(
                ORDER_PLACED,
                EmailCopy.of("Đã nhận đơn hàng", "Đã nhận đơn hàng", "Mã đơn {orderNo}")),
            Map.entry(
                PAYMENT_CONFIRMED,
                EmailCopy.of(
                    "Thanh toán thành công",
                    "Thanh toán thành công",
                    "Chúng tôi đã nhận {amount} KRW cho đơn {orderNo}.")),
            Map.entry(
                ORDER_RECEIPT,
                EmailCopy.of(
                    "Biên lai thanh toán",
                    "Biên lai thanh toán",
                    "Biên lai đơn {orderNo}: đã thanh toán {amount} KRW.")),
            Map.entry(
                VIRTUAL_ACCOUNT_ISSUED,
                EmailCopy.of(
                    "Đã cấp tài khoản ảo",
                    "Thông tin chuyển khoản",
                    "Đơn {orderNo}, số tiền {amount} KRW",
                    "{bank} {account}",
                    "Vui lòng chuyển khoản trước {dueAt}.")),
            Map.entry(
                ORDER_SHIPPED,
                EmailCopy.of(
                    "Đơn hàng đã được gửi đi",
                    "Đơn hàng đã được gửi đi",
                    "Đơn {orderNo}, vận đơn {trackingNo}")),
            Map.entry(
                ORDER_DELIVERED,
                EmailCopy.of(
                    "Đơn hàng đã giao", "Đơn hàng đã giao", "Đơn {orderNo} đã được giao.")),
            Map.entry(
                RETURN_UPDATE,
                EmailCopy.of(
                    "Cập nhật trả hàng", "Cập nhật trả hàng", "Yêu cầu {returnNo}: {status}")),
            Map.entry(
                PAYOUT_SENT,
                EmailCopy.of(
                    "Đã chuyển tiền thanh toán",
                    "Đã chuyển tiền thanh toán",
                    "Khoản thanh toán {payoutAmount} KRW kỳ {period} đã được chuyển.")),
            Map.entry(
                ACCOUNT_DELETION,
                EmailCopy.of(
                    "Đã nhận yêu cầu xóa tài khoản",
                    "Yêu cầu xóa tài khoản",
                    "Tài khoản và dữ liệu cá nhân sẽ bị xóa vào {deletionDate}.",
                    "Bạn có thể hủy trước thời điểm đó. Nếu không phải bạn yêu cầu, hãy liên hệ hỗ trợ.")),
            Map.entry(
                MARKETING_NOTICE, EmailCopy.of("[Quảng cáo] {headline}", "{headline}", "{body}")));
    return new LocaleCopy(t, "Đây là email tự động từ KOVIL.", "Hủy nhận email");
  }
}
