import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act } from "react";
import { createRoot, type Root } from "react-dom/client";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { RecoWeightsView } from "../api/reco";
import { RecoSettings } from "./RecoSettingsScreen";

const api = vi.hoisted(() => ({ get: vi.fn(), save: vi.fn(), preview: vi.fn() }));
vi.mock("../api/reco", () => ({ createRecoAdminApi: () => api, PREVIEW_LIMIT: 6 }));
vi.mock("../api/instance", () => ({ env: { apiBase: "https://api.test" }, client: {} }));

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

const SAVED: RecoWeightsView = {
  preference: 0.4,
  season: 0.2,
  recency: 0.2,
  popularity: 0.2,
  exploreEvery: 5,
  newExposureDays: 7,
};

let host: HTMLDivElement;
let root: Root;

const flush = () => act(async () => { await new Promise((r) => setTimeout(r, 20)); });

function mount() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  act(() => {
    root.render(
      <QueryClientProvider client={client}>
        <RecoSettings />
      </QueryClientProvider>,
    );
  });
}

const button = (label: string) =>
  [...host.querySelectorAll("button")].find((b) => b.textContent === label) as HTMLButtonElement;

const input = (selector: string) => host.querySelector(selector) as HTMLInputElement;

/** Sets a controlled input through the native setter so React sees a real change event. */
function setValue(el: HTMLInputElement, value: string) {
  const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, "value")!.set!;
  act(() => {
    setter.call(el, value);
    el.dispatchEvent(new Event("input", { bubbles: true }));
  });
}

const MAX_POLLS = 50;

/** Polls until `ready` holds; a single fixed flush races react-query on slow runners. */
async function waitUntil(ready: () => boolean) {
  for (let i = 0; i < MAX_POLLS && !ready(); i += 1) await flush();
}

const waitForSelector = (selector: string) => waitUntil(() => host.querySelector(selector) !== null);
const waitForText = (text: string) => waitUntil(() => (host.textContent ?? "").includes(text));

const click = (el: HTMLElement) => act(() => el.click());

beforeEach(() => {
  host = document.createElement("div");
  document.body.appendChild(host);
  root = createRoot(host);
  api.get.mockReset();
  api.save.mockReset();
  api.preview.mockReset().mockResolvedValue([]);
});

afterEach(() => {
  act(() => root.unmount());
  host.remove();
});

describe("RecoSettings", () => {
  it("loads the saved weights and keeps Save disabled until something changes", async () => {
    api.get.mockResolvedValue(SAVED);
    mount();
    await waitForText("Sum: 1.00");

    expect(host.textContent).toContain("Sum: 1.00");
    expect(button("Save").disabled).toBe(true);
    expect(button("Revert").disabled).toBe(true);
  });

  it("shows loading, then an error with a working retry", async () => {
    api.get.mockRejectedValueOnce(new Error("Network down")).mockResolvedValueOnce(SAVED);
    mount();
    expect(host.textContent).toContain("Loading");
    await waitForSelector('[role="alert"]');

    expect(host.querySelector('[role="alert"]')).not.toBeNull();
    click(button("Try again"));
    await waitForText("Sum: 1.00");

    expect(host.textContent).toContain("Sum: 1.00");
    expect(api.get).toHaveBeenCalledTimes(2);
  });

  it("blocks Save and names the problem when the exploration ratio is out of range", async () => {
    api.get.mockResolvedValue(SAVED);
    mount();
    await waitForSelector('input[type="number"]');

    setValue(input('input[type="number"]'), "1");

    expect(host.textContent).toContain("exploration ratio must be a whole number from 2 to 20");
    expect(button("Save").disabled).toBe(true);
  });

  it("rescales the other sliders so the sum stays 1.00 and saves the result", async () => {
    const next = { ...SAVED, preference: 0.6, season: 0.14, recency: 0.13, popularity: 0.13 };
    api.get.mockResolvedValueOnce(SAVED).mockResolvedValue(next);
    api.save.mockResolvedValue(next);
    mount();
    await waitForSelector("#reco-preference");

    setValue(input("#reco-preference"), "0.6");

    expect(input("#reco-season").value).toBe("0.14");
    expect(input("#reco-recency").value).toBe("0.13");
    expect(host.textContent).toContain("Sum: 1.00");
    expect(button("Save").disabled).toBe(false);

    click(button("Save"));
    await waitUntil(() => api.save.mock.calls.length > 0);

    expect(api.save).toHaveBeenCalledWith(next);
    await waitForText("Saved");
    expect(host.textContent).toContain("Saved");
  });

  it("reverts unsaved edits to the saved copy", async () => {
    api.get.mockResolvedValue(SAVED);
    mount();
    await waitForSelector("#reco-preference");

    setValue(input("#reco-preference"), "0.6");
    click(button("Revert"));

    expect(input("#reco-preference").value).toBe("0.4");
    expect(button("Save").disabled).toBe(true);
  });

  it("places one Discover preview tile per exploration ratio slot", async () => {
    api.get.mockResolvedValue(SAVED);
    mount();
    await waitForSelector("#reco-preference");

    const discoverCount = () => (host.textContent ?? "").split("Discover").length - 1;
    expect(discoverCount()).toBe(1);

    setValue(input('input[type="number"]'), "2");
    expect(discoverCount()).toBe(3);

    setValue(input('input[type="number"]'), "20");
    expect(discoverCount()).toBe(0);
  });
});
