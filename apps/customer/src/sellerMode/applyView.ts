import type { SellerApplication } from "../api/sellerMoney";

/**
 * Which application screen a customer sees on "Become a seller" (prototype s-apply, s-apply-done,
 * s-apply-rejected, s-approved). Pure: no React.
 */
export type ApplyView =
  | { readonly kind: "form" }
  | { readonly kind: "review"; readonly submittedAt: string }
  | { readonly kind: "rejected"; readonly reason: string | null }
  | { readonly kind: "approved"; readonly needsRoleRefresh: boolean };

/** null means no application yet (the server answered 404). */
export function applyView(application: SellerApplication | null, isSeller: boolean): ApplyView {
  if (application === null) return isSeller ? { kind: "approved", needsRoleRefresh: false } : { kind: "form" };
  switch (application.status) {
    case "APPROVED":
      return { kind: "approved", needsRoleRefresh: !isSeller };
    case "REJECTED":
      return { kind: "rejected", reason: application.reviewNote };
    default:
      return { kind: "review", submittedAt: application.submittedAt };
  }
}

/** My page entry: sellers switch modes, everyone else applies (the apply screen shows a pending review). */
export function myPageSellerEntry(isSeller: boolean): { readonly labelKey: string; readonly href: string } {
  return isSeller
    ? { labelKey: "shop.sellerMode", href: "/seller" }
    : { labelKey: "shop.becomeSeller", href: "/seller/onboarding/status" };
}
