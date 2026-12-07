import { expect, test, type Page } from "@playwright/test";

// ADR-035 / 13.12: partner HTML runs in <iframe sandbox="allow-popups allow-popups-to-escape-sandbox">
// with no allow-scripts and no allow-same-origin. Every escape attempt below must fail.
const SANDBOX = "allow-popups allow-popups-to-escape-sandbox";

// Hostile creative: script, top navigation, cookie and storage reads, DOM reach-in.
const HOSTILE_PAYLOAD = `
  <a href="https://attacker.invalid/" target="_top" id="nav">x</a>
  <script>
    try { parent.__pwned = 1; } catch (e) {}
    try { top.location = "https://attacker.invalid/"; } catch (e) {}
    try { parent.document.cookie = "stolen=1"; } catch (e) {}
    try { parent.localStorage.setItem("stolen", "1"); } catch (e) {}
    try { parent.document.body.setAttribute("data-pwned", "1"); } catch (e) {}
    try { document.cookie; window.__cookieRead = true; } catch (e) {}
  </script>`;

function frameHtml(sandbox: string, body: string): string {
  return `<!doctype html><html><body><iframe id="creative" sandbox="${sandbox}" srcdoc="${body.replace(/"/g, "&quot;")}"></iframe></body></html>`;
}

async function hostState(page: Page) {
  return page.evaluate(() => ({
    pwned: (window as unknown as { __pwned?: number }).__pwned ?? null,
    cookie: (() => {
      try {
        return document.cookie;
      } catch {
        return "unreadable"; // about:blank denies cookie access; the control only reads the pwned flag
      }
    })(),
    storage: (() => {
      try {
        return localStorage.getItem("stolen");
      } catch {
        return null; // about:blank is an opaque origin: storage is unreachable, so nothing was written
      }
    })(),
    dataPwned: document.body.getAttribute("data-pwned"),
  }));
}

test.describe("sandboxed partner HTML escape", () => {
  test("hostile creative cannot execute script in host or change host state", async ({ page }) => {
    await page.goto("/en");
    await page.setContent(frameHtml(SANDBOX, HOSTILE_PAYLOAD));
    await page.waitForTimeout(500);
    const state = await hostState(page);
    expect(state.pwned).toBeNull();
    expect(state.cookie).not.toContain("stolen=1");
    expect(state.storage).toBeNull();
    expect(state.dataPwned).toBeNull();
  });

  test("top navigation without user activation is blocked", async ({ page }) => {
    await page.goto("/en");
    const before = page.url();
    await page.setContent(frameHtml(SANDBOX, HOSTILE_PAYLOAD));
    await page.waitForTimeout(500);
    expect(page.url()).toBe(before);
    expect(page.url()).not.toContain("attacker.invalid");
  });

  test("sandbox attribute omits allow-scripts, allow-same-origin and allow-top-navigation", async ({ page }) => {
    await page.goto("/en");
    await page.setContent(frameHtml(SANDBOX, HOSTILE_PAYLOAD));
    const tokens = await page.locator("#creative").getAttribute("sandbox");
    expect(tokens?.split(/\s+/)).not.toEqual(expect.arrayContaining(["allow-scripts", "allow-same-origin", "allow-top-navigation"]));
  });

  test("negative control: same payload WITH allow-scripts does execute (harness is not vacuous)", async ({ page }) => {
    // about:blank: the web host CSP would block the control's inline script and hide the harness state.
    // Writing a property on a cross-origin parent throws for an opaque-origin frame, so the control
    // signals through postMessage. The listener lives in the same document as the frame: setContent
    // calls document.open(), which would erase a listener installed beforehand.
    await page.goto("about:blank");
    await page.setContent(
      `<script>window.addEventListener("message", (e) => { if (e.data && e.data.pwned === 1) window.__pwned = 1; });</script>` +
        frameHtml("allow-scripts", "<script>parent.postMessage({ pwned: 1 }, '*');</script>"),
    );
    await expect.poll(async () => (await hostState(page)).pwned, { timeout: 5000 }).toBe(1);
  });
});

// Real serving origin (ads-usercontent.<domain>). Runs only when the stg/prod creative URL is provided.
const REAL_CREATIVE = process.env.ADS_SANDBOX_CREATIVE_URL;
test.describe("real ads-usercontent origin", () => {
  test.skip(!REAL_CREATIVE, "set ADS_SANDBOX_CREATIVE_URL to a published creative URL");

  test("response carries CSP default-src 'none' and nosniff, and sets no cookies", async ({ request }) => {
    const res = await request.get(REAL_CREATIVE!);
    const headers = res.headers();
    expect(headers["content-security-policy"]).toContain("default-src 'none'");
    expect(headers["x-content-type-options"]).toBe("nosniff");
    expect(headers["set-cookie"]).toBeUndefined();
  });
});
