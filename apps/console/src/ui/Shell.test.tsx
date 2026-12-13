import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import type { ReactNode } from "react";
import { act } from "react";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import type { Me } from "../api/types";
import { t } from "../i18n/useT";
import { cleanup, renderUi } from "../settings/__tests__/framework/harness";

vi.mock("../api/instance", () => ({ env: { apiBase: "https://api.test" }, api: { logout: vi.fn() }, client: {} }));

const pendingMock = vi.fn<() => number | undefined>();
vi.mock("../chat/pendingChatCount", () => ({ usePendingChatCount: () => pendingMock() }));

let pathname = "/";
vi.mock("@tanstack/react-router", async () => {
  const { PageTitle } = await import("./primitives");
  return {
    Link: ({ to, children, className, ...rest }: { to: string; children: ReactNode; className?: string; "aria-label"?: string }) => (
      <a href={to} className={className} aria-label={rest["aria-label"]}>{children}</a>
    ),
    Outlet: () => <PageTitle>Page</PageTitle>,
    useRouterState: ({ select }: { select: (s: { location: { pathname: string } }) => string }) => select({ location: { pathname } }),
  };
});

const { Shell } = await import("./Shell");

const ME: Me = { id: "u1", displayName: "최운영", role: "ADMIN", mfaEnrolled: true };

beforeAll(() => {
  (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
});
afterEach(() => {
  cleanup();
  pendingMock.mockReset();
  pathname = "/";
});

const renderShell = async (me: Me = ME) => {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const host = renderUi(
    <QueryClientProvider client={client}>
      <Shell me={me} />
    </QueryClientProvider>,
  );
  await act(async () => {});
  return host;
};

const primaryLinks = (host: HTMLElement) =>
  [...host.querySelectorAll<HTMLAnchorElement>('[data-nav-group="primary"] a')].map((a) => a.textContent?.trim());

describe("Shell sidebar", () => {
  it("renders the primary items in prototype order", async () => {
    const host = await renderShell();
    expect(primaryLinks(host)).toEqual([
      t("aNav.dash"), t("aNav.today"), t("aNav.sellers"), t("aNav.fee"), t("aNav.coupons"), t("aNav.invoice"),
      t("aNav.chats"), t("aNav.refunds"), t("aNav.community"), t("aNav.members"), t("aNav.reco"), t("aNav.admins"),
    ]);
  });

  it("shows the chat and claims count badge only for a real positive count", async () => {
    pendingMock.mockReturnValue(9);
    let host = await renderShell();
    const chats = host.querySelector<HTMLAnchorElement>('[data-nav-group="primary"] a[href="/chat/escalations"]');
    expect(chats?.querySelector("em")?.textContent).toBe("9");
    cleanup();

    pendingMock.mockReturnValue(undefined);
    host = await renderShell();
    expect(host.querySelector('[data-nav-group="primary"] em')).toBeNull();
    cleanup();

    pendingMock.mockReturnValue(0);
    host = await renderShell();
    expect(host.querySelector('[data-nav-group="primary"] em')).toBeNull();
  });

  it("keeps other screens in a collapsed tools group that opens on demand", async () => {
    const host = await renderShell();
    const toggle = host.querySelector<HTMLButtonElement>('[data-nav-group="tools"] button');
    expect(toggle?.textContent).toContain(t("aNav.tools"));
    expect(toggle?.getAttribute("aria-expanded")).toBe("false");
    expect(host.querySelector('[data-nav-group="tools"] a[href="/review"]')).toBeNull();
    act(() => toggle?.click());
    expect(toggle?.getAttribute("aria-expanded")).toBe("true");
    expect(host.querySelector('[data-nav-group="tools"] a[href="/review"]')).not.toBeNull();
  });

  it("opens the tools group when the current page is one of its screens", async () => {
    pathname = "/audit";
    const host = await renderShell();
    expect(host.querySelector('[data-nav-group="tools"] a[href="/audit"]')).not.toBeNull();
  });

  it("gates both groups by role for STAFF", async () => {
    const host = await renderShell({ ...ME, role: "STAFF" });
    expect(host.querySelector('[data-nav-group="tools"]')).not.toBeNull();
    expect(primaryLinks(host)).not.toContain(t("aNav.admins"));
  });
});

describe("Shell footer and top bar", () => {
  it("shows name · role and the 2-step verification line when MFA is enrolled", async () => {
    const host = await renderShell();
    const foot = host.querySelector('[data-testid="side-foot"]');
    expect(foot?.textContent).toContain(`최운영 · ${t("roles.ADMIN")}`);
    expect(foot?.textContent).toContain(t("aNav.mfaDone"));
  });

  it("omits the 2-step verification line without MFA", async () => {
    const host = await renderShell({ ...ME, mfaEnrolled: false });
    expect(host.querySelector('[data-testid="side-foot"]')?.textContent).not.toContain(t("aNav.mfaDone"));
  });

  it("keeps the language toggle and sign out in the footer", async () => {
    const host = await renderShell();
    const foot = host.querySelector('[data-testid="side-foot"]');
    expect(foot?.querySelector(`button[aria-label="${t("cn.switchLanguage")}"]`)).not.toBeNull();
    expect([...(foot?.querySelectorAll("button") ?? [])].some((b) => b.textContent === t("cn.signOut"))).toBe(true);
  });

  it("puts the bell in the page top bar, with the pink dot only when work is waiting", async () => {
    pendingMock.mockReturnValue(3);
    let host = await renderShell();
    const bell = host.querySelector(`header a[aria-label="${t("aNav.notifications")}"]`);
    expect(bell).not.toBeNull();
    expect(bell?.querySelector("i")).not.toBeNull();
    cleanup();

    pendingMock.mockReturnValue(0);
    host = await renderShell();
    expect(host.querySelector(`header a[aria-label="${t("aNav.notifications")}"] i`)).toBeNull();
  });
});
