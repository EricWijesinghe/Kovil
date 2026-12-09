import { apiRequest } from "../api/client";

export type SignupMethod = "KAKAO" | "EMAIL" | "PHONE";

/** Personal info for the account screen. email and phone are null when not on file. */
export interface PersonalProfile {
  name: string;
  email: string | null;
  phone: string | null;
  signupMethod: SignupMethod;
}

export const getMyProfile = (token: string) =>
  apiRequest<PersonalProfile>("/v1/me/profile", { token });

/** Needs the step-up token from issueStepUpToken; the server rejects the change without it. */
export const changeMyPhone = (token: string, stepUpToken: string, phone: string) =>
  apiRequest<PersonalProfile>("/v1/me/phone", { method: "PUT", token, stepUpToken, body: { phone } });
