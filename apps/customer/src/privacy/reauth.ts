import { ApiError } from "../api/client";
import { requestStepUpOtp, type StepUpChannel } from "./privacyApi";

// "TOTP" means the account has an authenticator enrolled, so no OTP is sent.
export type Reauth = { mode: StepUpChannel | "TOTP" };

const CHANNELS: StepUpChannel[] = ["EMAIL", "PHONE"];

/** Sends an OTP to the first channel the account has on file. Falls back to TOTP when none accepts it. */
export async function startReauth(token: string): Promise<Reauth> {
  for (const channel of CHANNELS) {
    try {
      await requestStepUpOtp(token, channel);
      return { mode: channel };
    } catch (err: unknown) {
      if (!(err instanceof ApiError && err.status === 400)) throw err;
    }
  }
  return { mode: "TOTP" };
}
