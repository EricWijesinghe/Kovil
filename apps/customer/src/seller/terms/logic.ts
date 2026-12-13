import type { ApplicationStatus } from "../../api/sellerMoney";

export type ApplicantDestination = "wizard" | "rejected" | "terms";

/**
 * Where an applicant belongs. A rejected application goes to its reason screen. An approved seller
 * who has not agreed to the current terms goes to the terms gate first. Unknown terms state (null)
 * keeps the wizard, so a network blip never locks a seller out.
 */
export function applicantDestination(
  status: ApplicationStatus | null,
  termsAgreed: boolean | null,
): ApplicantDestination {
  if (status === "REJECTED") return "rejected";
  if (status === "APPROVED" && termsAgreed === false) return "terms";
  return "wizard";
}

/** Layout gate: a seller who has not agreed to the current terms may only open the terms screen. */
export function mustAgreeTerms(termsAgreed: boolean | null): boolean {
  return termsAgreed === false;
}
