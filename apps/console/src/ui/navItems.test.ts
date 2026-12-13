import { describe, expect, it } from "vitest";
import { translate } from "../i18n";
import { NAV, PRIMARY_NAV, TOOLS_NAV, visibleNav } from "./navItems";

// Prototype a-* sidebar (kovil-mvp-prototype js/core.js ANAV): id, icon, Korean label, route.
// 공지 (notice, a-notices) is left out until the notices screen lands on main (PR #794); add it in prototype slot 12.
const PROTOTYPE = [
  ["dash", "grid", "대시보드", "/"],
  ["today", "tag", "오늘 등록 상품", "/products/today"],
  ["seller", "store", "판매자", "/sellers"],
  ["fee", "percent", "수수료", "/fees"],
  ["coupon", "ticket", "쿠폰·포인트", "/coupons-points"],
  ["order", "truck", "주문·송장 감시", "/orders"],
  ["cs", "chat", "채팅·클레임", "/chat/escalations"],
  ["fin", "refund", "환불·정산", "/finance"],
  ["comm", "ootd", "커뮤니티", "/community"],
  ["member", "users", "회원", "/user-lookup"],
  ["reco", "settings", "추천 설정", "/reco"],
  ["admins", "shield", "관리자 계정", "/admins"],
] as const;

// Every route the sidebar offered before the prototype order; none may become unreachable.
const PREVIOUS_ROUTES = [
  "/", "/review", "/sellers", "/fees", "/coupons-points", "/orders", "/support", "/returns", "/payouts",
  "/review-reports", "/users", "/reco", "/admins", "/community", "/seller-applications", "/cms/pages", "/finance",
  "/funnel", "/languages", "/audit", "/recon-breaks", "/flags", "/deals", "/fraud", "/ops/brief", "/trust",
  "/trust/takedowns", "/media/moderation", "/user-lookup", "/chat/escalations", "/settings", "/health", "/security",
];

describe("admin sidebar nav", () => {
  it("lists the prototype a-* items in prototype order with prototype icons and routes", () => {
    expect(PRIMARY_NAV.map((n) => [n.id, n.icon, translate("ko", n.label), n.to])).toEqual(PROTOTYPE);
  });

  it("uses English labels in en", () => {
    expect(PRIMARY_NAV.map((n) => translate("en", n.label))).toEqual([
      "Dashboard", "Today's listings", "Sellers", "Fees", "Coupons & points", "Order & tracking watch",
      "Chat & claims", "Refunds & settlement", "Community", "Members", "Recommendation settings", "Admin accounts",
    ]);
  });

  it("keeps every previous screen reachable, primary or under the tools group", () => {
    const routes = new Set(NAV.map((n) => n.to));
    for (const to of PREVIOUS_ROUTES) expect(routes.has(to), to).toBe(true);
    expect(TOOLS_NAV.map((n) => n.to)).toContain("/review");
  });

  it("gives each item a unique id and route", () => {
    expect(new Set(NAV.map((n) => n.id)).size).toBe(NAV.length);
    expect(new Set(NAV.map((n) => n.to)).size).toBe(NAV.length);
  });

  it("resolves every label in ko and en (no raw translation keys on screen)", () => {
    for (const item of NAV) {
      for (const locale of ["ko", "en"]) {
        expect(translate(locale, item.label), `${locale}:${item.label}`).not.toBe(item.label);
      }
    }
    for (const key of ["aNav.tools", "aNav.mfaDone", "aNav.notifications", "aNav.pending"]) {
      for (const locale of ["ko", "en"]) expect(translate(locale, key), `${locale}:${key}`).not.toBe(key);
    }
  });

  it("hides items the role may not open, in both groups", () => {
    const staff = visibleNav("STAFF");
    expect(staff.primary.map((n) => n.id)).toEqual(["dash", "today", "seller", "order", "cs", "comm", "member"]);
    expect(staff.tools.some((n) => n.id === "audit")).toBe(false);
    expect(staff.tools.some((n) => n.id === "review")).toBe(true);
    const admin = visibleNav("ADMIN");
    expect(admin.primary.map((n) => n.id)).toEqual(PROTOTYPE.map(([id]) => id));
    expect(admin.tools.some((n) => n.id === "flags")).toBe(false);
    expect(visibleNav("DEVELOPER").tools.some((n) => n.id === "flags")).toBe(true);
  });
});
