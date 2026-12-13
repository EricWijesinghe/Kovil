// UX gate only: the server enforces every rule (ADR-012, ADR-018/019). Mirrors apps/console/src/auth/policy.ts;
// policy.test.ts fails when the two drift.
export const ROLES = ["CUSTOMER", "SELLER", "STAFF", "FINANCE", "ADMIN", "DEVELOPER"] as const;
export type Role = (typeof ROLES)[number];

export const ROLE_RANK: Record<Role, number> = {
  CUSTOMER: 0,
  SELLER: 1,
  STAFF: 2,
  FINANCE: 3,
  ADMIN: 4,
  DEVELOPER: 5,
};

/** Staff roles allowed into the Manager app: the console roles. */
export const MANAGER_ROLES = ["STAFF", "FINANCE", "ADMIN", "DEVELOPER"] as const satisfies readonly Role[];

const isRole = (r: unknown): r is Role => typeof r === "string" && (ROLES as readonly string[]).includes(r);

/** Highest granted role; unknown strings are ignored and no roles means CUSTOMER. */
export const primaryRole = (roles: readonly unknown[]): Role =>
  roles.filter(isRole).reduce<Role>((best, r) => (ROLE_RANK[r] > ROLE_RANK[best] ? r : best), "CUSTOMER");

export const isManagerRole = (role: Role): boolean => (MANAGER_ROLES as readonly Role[]).includes(role);

/** Hierarchy check: DEVELOPER > ADMIN > FINANCE > STAFF. */
export const atLeast = (role: Role, min: Role): boolean => ROLE_RANK[role] >= ROLE_RANK[min];

/**
 * Manager sections and the console screen whose minimum role they reuse (apps/console SCREEN_MIN_ROLE).
 * DEVELOPER-only console screens (flags, keys, branding) are web-only and have no section here.
 */
export const SECTION_MIN_ROLE = {
  dashboard: "STAFF",
  sellerApplications: "STAFF",
  review: "STAFF",
  orders: "STAFF",
  claims: "STAFF",
  chatEscalations: "STAFF",
  reports: "STAFF",
  notices: "STAFF",
  userLookup: "STAFF",
  points: "STAFF",
  coupons: "ADMIN",
} as const satisfies Record<string, Role>;

export type SectionKey = keyof typeof SECTION_MIN_ROLE;

export const SECTION_KEYS = Object.keys(SECTION_MIN_ROLE) as SectionKey[];

export const sectionAllowed = (role: Role, key: SectionKey): boolean => atLeast(role, SECTION_MIN_ROLE[key]);

/** Seller coupon Stop is an ADMIN action (A2-06), same as the console. */
export const canStopCoupons = (role: Role): boolean => atLeast(role, "ADMIN");

/** Points policy edits stay in the console; manual grant and reclaim follow the points screen (STAFF+, server re-checks). */
export const canAdjustPoints = (role: Role): boolean => atLeast(role, "STAFF");

/**
 * Discretionary refund approval (money out) stays on the PC console: the server has no step-up on that route yet, and a
 * lost phone must not be able to approve refunds. The Manager only files the request (A-16).
 */
export const REFUND_APPROVAL_WEB_ONLY = true;

/** Member contact reveal is ADMIN+ in the console (trustRules.canRevealPii); the server enforces support:pii:reveal. */
export const canRevealPii = (role: Role): boolean => atLeast(role, "ADMIN");
