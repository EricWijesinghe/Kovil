import { act } from "react";
import { createRoot } from "react-dom/client";
import { describe, expect, it } from "vitest";
import { ICON_PATHS, ICON_STROKE, Icon, type IconName } from "./icons";

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

const render = (name: IconName) => {
  const host = document.createElement("div");
  document.body.append(host);
  act(() => createRoot(host).render(<Icon name={name} />));
  return host;
};

describe("Icon", () => {
  it("uses the 1.8px line spec and hides decorative glyphs from assistive tech", () => {
    const svg = render("grid").querySelector("svg");
    expect(svg?.getAttribute("stroke-width")).toBe(String(ICON_STROKE));
    expect(svg?.getAttribute("stroke")).toBe("currentColor");
    expect(svg?.getAttribute("aria-hidden")).toBe("true");
  });

  it("renders one path per geometry entry", () => {
    for (const name of Object.keys(ICON_PATHS) as IconName[]) {
      const paths = render(name).querySelectorAll("path");
      expect(paths.length).toBe(ICON_PATHS[name].length);
    }
  });
});
