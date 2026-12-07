import { describe, expect, it, vi } from "vitest";
import { productViewName, transitionNavigate } from "./viewTransition";

describe("transitionNavigate", () => {
  it("navigates directly when the browser has no View Transitions", () => {
    const navigate = vi.fn();
    transitionNavigate(navigate, "/en/products/1", {}, { matchMedia: undefined } as unknown as Window);
    expect(navigate).toHaveBeenCalledOnce();
  });

  it("navigates directly under reduced motion even when supported", () => {
    const navigate = vi.fn();
    const startViewTransition = vi.fn();
    transitionNavigate(navigate, "/en/products/1", { startViewTransition }, {} as Window, true);
    expect(startViewTransition).not.toHaveBeenCalled();
    expect(navigate).toHaveBeenCalledOnce();
  });

  it("wraps the navigation in a view transition when supported", () => {
    const navigate = vi.fn();
    const startViewTransition = vi.fn();
    transitionNavigate(navigate, "/en/products/1", { startViewTransition }, {} as Window, false);
    expect(startViewTransition).toHaveBeenCalledOnce();
    expect(navigate).not.toHaveBeenCalled();
  });
});

describe("productViewName", () => {
  it("produces a valid CSS identifier", () => {
    expect(productViewName("sku 12/a")).toBe("product-sku-12-a");
  });
});
