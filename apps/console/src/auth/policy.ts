// UX gate only: the server enforces every rule (ADR-012, ADR-018/019). Keep in sync with the backend PermissionEvaluator.
export const ROLES = ["CUSTOMER", "SELLER", "STAFF", "FINANCE", "ADMIN", "DEVELOPER"] as const;
export type Role = (typeof ROLES)[number];

/** Mirrors the backend Role order: DEVELOPER > ADMIN > FINANCE > STAFF. */
export const ROLE_RANK: Record<Role, number> = { CUSTOMER: 0, SELLER: 1, STAFF: 2, FINANCE: 3, ADMIN: 4, DEVELOPER: 5 };

/** Roles allowed into the console at all. */
export const CONSOLE_ROLES = ["STAFF", "FINANCE", "ADMIN", "DEVELOPER"] as const satisfies readonly Role[];

/** Highest granted role; no roles means CUSTOMER. */
export const primaryRole = (roles: readonly Role[]): Role =>
  roles.reduce<Role>((best, r) => (ROLE_RANK[r] > ROLE_RANK[best] ? r : best), "CUSTOMER");

export const isConsoleRole = (role: Role): boolean => (CONSOLE_ROLES as readonly Role[]).includes(role);

/** Hierarchy check: DEVELOPER > ADMIN > FINANCE > STAFF. */
export const atLeast = (role: Role, min: Role): boolean => ROLE_RANK[role] >= ROLE_RANK[min];

/** Critical settings: DEVELOPER only. ADMIN neither sees nor edits them (ADR-019). */
export const canSeeSetting = (role: Role, critical: boolean): boolean =>
  critical ? role === "DEVELOPER" : atLeast(role, "ADMIN");

export const canEditSetting = canSeeSetting;

/** Grant `next` to a user whose current role is `current`. ADMIN can never grant ADMIN or DEVELOPER. */
export function mayAssignRole(actor: Role, current: Role, next: Role): boolean {
  if (actor === "DEVELOPER") return true;
  // ADMIN (총괄) may add admins and staff, never grants DEVELOPER and never changes a peer ADMIN or a DEVELOPER.
  return actor === "ADMIN" && ROLE_RANK[current] < ROLE_RANK.ADMIN && next !== "DEVELOPER";
}

/** Nobody edits their own role (ADR-012). */
export const mayEditUserRole = (actor: Role, actorId: string, target: { id: string; role: Role }, next: Role): boolean =>
  actorId !== target.id && mayAssignRole(actor, target.role, next);

export const canReadAudit = (role: Role): boolean => atLeast(role, "ADMIN");

/** Seller coupon review, Stop and the duplicate-rule toggle are ADMIN actions (A2-06); the server re-checks. */
export const canManageSellerCoupons = (role: Role): boolean => atLeast(role, "ADMIN");

/** Category commission and the PG contract rate stay ADMIN; the server re-checks settlement:fee:manage. */
export const canEditCommission = (role: Role): boolean => atLeast(role, "ADMIN");

/** 결제수수료 (payment fee) is also 재무's (SP 2.8); the server re-checks settlement:paymentfee:manage. */
export const canEditPaymentFee = (role: Role): boolean => atLeast(role, "FINANCE");

/**
 * Minimum role per console screen. FINANCE ranks above STAFF, so a FINANCE floor opens a screen to
 * FINANCE, ADMIN and DEVELOPER and never to STAFF.
 */
export const SCREEN_MIN_ROLE = {
  dashboard: "STAFF",
  review: "STAFF",
  sellers: "STAFF",
  orders: "STAFF",
  points: "STAFF",
  community: "STAFF",
  cms: "STAFF",
  reviewReports: "STAFF",
  sellerApplications: "STAFF",
  returns: "STAFF",
  payouts: "STAFF",
  fees: "FINANCE",
  finance: "FINANCE",
  funnel: "STAFF",
  languages: "STAFF",
  coupons: "ADMIN",
  users: "ADMIN",
  adminAccounts: "ADMIN",
  audit: "ADMIN",
  settings: "ADMIN",
  health: "ADMIN",
  recon: "ADMIN",
  flags: "DEVELOPER",
  deals: "ADMIN",
  reco: "ADMIN",
  support: "STAFF",
  fraud: "STAFF",
  opsBrief: "ADMIN",
  trust: "STAFF",
  takedowns: "STAFF",
  media: "STAFF",
  userLookup: "STAFF",
  chatEscalations: "STAFF",
  security: "STAFF",
  chatJoin: "STAFF",
  claims: "STAFF",
} as const satisfies Record<string, Role>;

export type ScreenKey = keyof typeof SCREEN_MIN_ROLE;
