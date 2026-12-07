/** Same-document View Transitions for client navigations. Falls back to a plain navigate where unsupported (the page fade in .k-page covers that). */

type ViewTransitionDoc = { startViewTransition?: (update: () => Promise<void>) => unknown };

const ROUTE_WAIT_MS = 1000;

/** Stable CSS view-transition-name for a product card and its detail image (must be a valid identifier). */
export function productViewName(id: string): string {
  return `product-${id.replace(/[^a-zA-Z0-9_-]/g, "-")}`;
}

/** Resolves once the URL reaches `path` (the App Router commits the route and URL together), or after a timeout. */
function untilPath(path: string, win: Pick<Window, "location" | "requestAnimationFrame">, now: () => number): Promise<void> {
  return new Promise((resolve) => {
    const started = now();
    const tick = () => {
      if (win.location.pathname === path || now() - started > ROUTE_WAIT_MS) resolve();
      else win.requestAnimationFrame(tick);
    };
    win.requestAnimationFrame(tick);
  });
}

/** Runs `navigate` inside a same-document view transition when the browser supports it and motion is allowed. */
export function transitionNavigate(
  navigate: () => void,
  path: string,
  doc: ViewTransitionDoc | undefined = typeof document === "undefined" ? undefined : document,
  win: Window | undefined = typeof window === "undefined" ? undefined : window,
  reducedMotion = win?.matchMedia?.("(prefers-reduced-motion: reduce)").matches ?? false,
): void {
  if (!doc?.startViewTransition || !win || reducedMotion) {
    navigate();
    return;
  }
  doc.startViewTransition(async () => {
    navigate();
    await untilPath(path, win, () => win.performance.now());
  });
}
