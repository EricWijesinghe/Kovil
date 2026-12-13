/**
 * KOVIL guidance drawn above the Toss window on web (c-pay-3ds KRW + 3-D Secure banner, c-kr-pg English help chip).
 * The PG page itself belongs to Toss; this only floats text over it while requestPayment is open.
 * Mobile web redirects to the PG, so the overlay goes with the page; the checkout notice and guide screen cover that case.
 */
import { color } from "@kovil/ui";
export interface PgOverlaySpec {
  readonly placement: "top" | "bottom";
  readonly title: string;
  readonly lines: readonly string[];
}

// Above the PG iframe, which also uses a very high z-index; re-appending keeps this element last in the stacking order.
const MAX_Z = "2147483647";

/** Mounts the overlay; returns the function that removes it. No-op where there is no DOM. */
export function showPgOverlay(spec: PgOverlaySpec): () => void {
  if (typeof document === "undefined") return () => undefined;
  const box = document.createElement("div");
  box.setAttribute("role", "status");
  box.setAttribute("data-kovil-pg-overlay", spec.placement);
  Object.assign(box.style, {
    position: "fixed",
    left: "12px",
    right: "12px",
    [spec.placement]: "12px",
    zIndex: MAX_Z,
    background: color.light.paper,
    color: color.text,
    border: `1px solid ${color.line}`,
    borderRadius: "12px",
    padding: "10px 14px",
    font: "13px/1.45 -apple-system, system-ui, sans-serif",
    pointerEvents: "none",
  });
  const title = document.createElement("b");
  title.textContent = spec.title;
  box.appendChild(title);
  for (const line of spec.lines) {
    const row = document.createElement("div");
    row.textContent = line;
    box.appendChild(row);
  }
  document.body.appendChild(box);
  const keepOnTop = new MutationObserver(() => {
    if (document.body.lastElementChild !== box) document.body.appendChild(box);
  });
  keepOnTop.observe(document.body, { childList: true });
  return () => {
    keepOnTop.disconnect();
    box.remove();
  };
}

/** Runs the PG request with the overlay shown, removing it once the window closes or fails. */
export async function withPgOverlay<T>(spec: PgOverlaySpec, run: () => Promise<T>): Promise<T> {
  const hide = showPgOverlay(spec);
  try {
    return await run();
  } finally {
    hide();
  }
}
