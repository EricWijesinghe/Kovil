package com.kovil.auth.internal;

import com.kovil.auth.api.OtpChannel;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Email or phone OTP sign-in. The first successful verify creates the CUSTOMER account. */
@Service
public class OtpLoginService {

  private final OtpService otp;
  private final UserAccounts accounts;
  private final SessionService sessions;
  private final TurnstileVerifier turnstile;

  OtpLoginService(
      OtpService otp, UserAccounts accounts, SessionService sessions, TurnstileVerifier turnstile) {
    this.otp = otp;
    this.accounts = accounts;
    this.sessions = sessions;
    this.turnstile = turnstile;
  }

  /** Returns the device id to hand back to the client (see {@link OtpService#send}). */
  public String requestEmail(String email, String turnstileToken, ClientInfo info) {
    turnstile.verify(turnstileToken, info.ip());
    return otp.send(OtpChannel.EMAIL, UserAccounts.normalizeEmail(email), info);
  }

  public String requestPhone(String phone, String turnstileToken, ClientInfo info) {
    turnstile.verify(turnstileToken, info.ip());
    return otp.send(OtpChannel.PHONE, phone, info);
  }

  public AuthDtos.Session verify(AuthDtos.OtpVerify req, ClientInfo info) {
    if ((req.email() == null) == (req.phone() == null)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          ErrorCode.VALIDATION_FAILED,
          "Send exactly one of email or phone");
    }
    if (req.email() != null) {
      String email = UserAccounts.normalizeEmail(req.email());
      otp.verify(OtpChannel.EMAIL, email, req.code());
      UserAccount user =
          accounts
              .findByEmail(email)
              .orElseGet(() -> accounts.createCustomer(email, null, null, info.locale()));
      return start(user, LoginEvents.Method.EMAIL_OTP, info);
    }
    otp.verify(OtpChannel.PHONE, req.phone(), req.code());
    UserAccount user =
        accounts
            .findByPhone(req.phone())
            .orElseGet(() -> accounts.createCustomer(null, req.phone(), null, info.locale()));
    return start(user, LoginEvents.Method.PHONE_OTP, info);
  }

  private AuthDtos.Session start(UserAccount user, LoginEvents.Method method, ClientInfo info) {
    if (user.status() != UserStatus.ACTIVE) {
      throw new ApiException(
          HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid credentials");
    }
    return sessions.start(user, method, info);
  }
}
