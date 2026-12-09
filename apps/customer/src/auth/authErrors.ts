/** Errors that belong under the password field rather than in the form-level caption. */
const PASSWORD_FIELD_CODES = new Set(["INVALID_CREDENTIALS", "ACCOUNT_LOCKED"]);

/** Sign-up 409 codes that say which login the existing account uses (server: AuthErrorCodes). */
export type TakenCode = "EMAIL_TAKEN_KAKAO" | "EMAIL_TAKEN_EMAIL_CODE";

export const isPasswordFieldError = (code: string): boolean => PASSWORD_FIELD_CODES.has(code);

export const isTakenCode = (code: string): code is TakenCode =>
  code === "EMAIL_TAKEN_KAKAO" || code === "EMAIL_TAKEN_EMAIL_CODE";

/** Which single login to offer for an existing account. */
export const takenAction = (code: TakenCode): "kakao" | "emailCode" =>
  code === "EMAIL_TAKEN_KAKAO" ? "kakao" : "emailCode";
