package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.DeliveryNote;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

/**
 * Renders the buyer's English memo chips and entrance code into the Korean text the courier reads
 * on the waybill. The buyer never types Korean; the server owns the wording.
 */
public final class DeliveryMemo {

  static final int MAX_MESSAGE = 300;
  private static final Map<String, String> CHIPS =
      Map.of(
          "LEAVE_AT_DOOR", "문 앞에 놓아 주세요",
          "LEAVE_WITH_SECURITY", "경비실에 맡겨 주세요",
          "TEXT_INSTEAD_OF_CALL", "전화 대신 문자 주세요",
          "CALL_BEFORE_DELIVERY", "배송 전에 전화 주세요");
  private static final Pattern ENTRANCE = Pattern.compile("[0-9A-Za-z*#]{1,20}");

  private DeliveryMemo() {}

  /** Null when the buyer chose nothing, so the order keeps no message. */
  public static String render(DeliveryNote note) {
    if (note == null) {
      return null;
    }
    List<String> parts = new ArrayList<>();
    for (String code : note.memoCodes() == null ? List.<String>of() : note.memoCodes()) {
      String ko = CHIPS.get(code);
      if (ko == null) {
        throw invalid("unknown delivery memo code");
      }
      parts.add(ko);
    }
    String entrance = note.entranceCode() == null ? "" : note.entranceCode().strip();
    if (!entrance.isEmpty()) {
      if (!ENTRANCE.matcher(entrance).matches()) {
        throw invalid("entrance code must be 1-20 letters, digits, * or #");
      }
      parts.add("공동현관 비밀번호 " + entrance);
    }
    if (parts.isEmpty()) {
      return null;
    }
    String message = String.join(" / ", parts);
    if (message.length() > MAX_MESSAGE) {
      throw invalid("delivery memo is too long");
    }
    return message;
  }

  private static ApiException invalid(String message) {
    return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, message);
  }
}
