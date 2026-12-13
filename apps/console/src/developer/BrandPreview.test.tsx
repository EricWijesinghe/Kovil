import { createRoot } from "react-dom/client";
import { act, type ReactElement } from "react";
import { afterEach, describe, expect, it } from "vitest";
import { BrandPreview } from "./BrandPreview";

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

function render(node: ReactElement): HTMLDivElement {
  const host = document.createElement("div");
  document.body.appendChild(host);
  act(() => createRoot(host).render(node));
  return host;
}

afterEach(() => {
  document.body.innerHTML = "";
});

describe("BrandPreview", () => {
  it("shows the locked wordmark and company colours by default", () => {
    const host = render(<BrandPreview draft={{}} logoUrl={null} />);
    expect(host.querySelector("img")).toBeNull();
    expect(host.querySelector('[aria-label="kovil STYLE"]')).not.toBeNull();
    expect(host.querySelector("button")?.getAttribute("style")).toContain("rgb(17, 17, 17)");
  });

  it("shows the custom logo, app name and draft colour", () => {
    const draft = { "store.name": "코빌", "brand.primary_color": "#E5226F", "legal.company_name": "KOVIL Inc." };
    const host = render(<BrandPreview draft={draft} logoUrl="https://cdn.example.test/l.webp" />);
    expect(host.querySelector("img")?.getAttribute("src")).toBe("https://cdn.example.test/l.webp");
    expect(host.textContent).toContain("코빌");
    expect(host.textContent).toContain("KOVIL Inc.");
    expect(host.querySelector("button")?.getAttribute("style")).toContain("rgb(229, 34, 111)");
  });

  it("ignores an invalid colour while typing", () => {
    const host = render(<BrandPreview draft={{ "brand.primary_color": "#12" }} logoUrl={null} />);
    expect(host.querySelector("button")?.getAttribute("style")).toContain("rgb(17, 17, 17)");
  });
});
