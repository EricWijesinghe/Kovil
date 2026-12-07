import { ApiError } from "../api/client";

/** Header the server reads for step-up proof (StepUpVerifier.HEADER). */
export const STEP_UP_HEADER = "X-Step-Up-Token";

export interface StepUpIssued {
  stepUpToken: string;
  expiresAt: string;
}

/** Headers carrying a step-up token, or undefined so plain requests stay unchanged. */
export const stepUpHeaders = (token?: string): Record<string, string> | undefined =>
  token ? { [STEP_UP_HEADER]: token } : undefined;

const hasCode = (e: unknown, code: string): boolean => e instanceof ApiError && e.code === code;

/** Asks for a TOTP code; `invalid` is true after a wrong code. Resolves null when cancelled. */
export type StepUpPrompt = (invalid: boolean) => Promise<string | null>;

/**
 * Runs `attempt`. On 412 STEP_UP_REQUIRED, prompts for a code (re-prompting after a wrong one),
 * exchanges it for a 5 min token and retries once with that token. Cancel rethrows the 412.
 */
export async function withStepUp<T>(
  attempt: (stepUpToken?: string) => Promise<T>,
  prompt: StepUpPrompt,
  exchange: (code: string) => Promise<StepUpIssued>,
): Promise<T> {
  try {
    return await attempt();
  } catch (e) {
    if (!hasCode(e, "STEP_UP_REQUIRED")) throw e;
    const stepUpToken = await obtainToken(prompt, exchange, e);
    return attempt(stepUpToken);
  }
}

async function obtainToken(prompt: StepUpPrompt, exchange: (code: string) => Promise<StepUpIssued>, original: unknown): Promise<string> {
  let invalid = false;
  for (;;) {
    const code = await prompt(invalid);
    if (code === null) throw original;
    try {
      return (await exchange(code)).stepUpToken;
    } catch (err) {
      if (!hasCode(err, "INVALID_CREDENTIALS")) throw err;
      invalid = true;
    }
  }
}
