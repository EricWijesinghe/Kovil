import type { IntegrationStatus, IssuedApiKey } from "../../api/solutionIntegration";

/** Mirrors SolutionIntegrationService.MAX_NAME_LENGTH. */
export const SOLUTION_NAME_MAX = 80;

export type IntegrationActionResult<T = void> = { ok: true; value: T } | { ok: false; errorKey: string };

export interface IntegrationApi {
  issueApiKey(solutionName: string): Promise<IssuedApiKey>;
  disconnect(): Promise<unknown>;
}

/** Returns an i18n key when the name cannot be sent; null when it is usable. */
export function validateSolutionName(input: string): "sellerIntegration.errors.nameInvalid" | null {
  const name = input.trim();
  return name.length > 0 && name.length <= SOLUTION_NAME_MAX ? null : "sellerIntegration.errors.nameInvalid";
}

export function isConnected(status: IntegrationStatus): boolean {
  return status === "CONNECTED";
}

/** Issue or rotate. A rotate replaces the previous key, which then stops working. */
export async function runIssueKey(api: IntegrationApi, input: string): Promise<IntegrationActionResult<IssuedApiKey>> {
  const problem = validateSolutionName(input);
  if (problem) return { ok: false, errorKey: problem };
  try {
    return { ok: true, value: await api.issueApiKey(input.trim()) };
  } catch {
    return { ok: false, errorKey: "sellerIntegration.errors.issueFailed" };
  }
}

export async function runDisconnect(api: IntegrationApi): Promise<IntegrationActionResult> {
  try {
    await api.disconnect();
    return { ok: true, value: undefined };
  } catch {
    return { ok: false, errorKey: "sellerIntegration.errors.disconnectFailed" };
  }
}
