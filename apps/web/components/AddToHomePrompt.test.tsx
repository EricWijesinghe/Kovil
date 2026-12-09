// @vitest-environment jsdom
import { afterEach, beforeEach, describe, expect, it } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { ADD_HOME_DISMISS_KEY, VISITS_KEY } from "@/lib/pwa";
import { AddToHomePrompt, type AddToHomeLabels } from "./AddToHomePrompt";

const labels: AddToHomeLabels = {
  title: "Add KOVIL to your home screen",
  body: "Get shipping alerts like an app.",
  close: "Not now",
  install: "Install KOVIL",
  more: "See all steps",
  moreHref: "/en/add-to-home",
  steps: ["Tap Share", "Choose Add to Home Screen"],
};

describe("AddToHomePrompt", () => {
  beforeEach(() => {
    window.localStorage.clear();
    window.sessionStorage.clear();
  });
  afterEach(cleanup);

  it("stays hidden on the first visit and counts it", () => {
    render(<AddToHomePrompt labels={labels} />);
    expect(screen.queryByRole("complementary")).toBeNull();
    expect(window.localStorage.getItem(VISITS_KEY)).toBe("1");
  });

  it("shows on the second session and stores the dismissal", () => {
    window.localStorage.setItem(VISITS_KEY, "1");
    render(<AddToHomePrompt labels={labels} />);
    expect(screen.getByRole("complementary", { name: labels.title })).toBeTruthy();
    expect(window.localStorage.getItem(VISITS_KEY)).toBe("2");
    fireEvent.click(screen.getByRole("button", { name: "Not now" }));
    expect(window.localStorage.getItem(ADD_HOME_DISMISS_KEY)).not.toBeNull();
    expect(screen.queryByRole("complementary")).toBeNull();
  });

  it("does not count a second mount in the same session", () => {
    window.localStorage.setItem(VISITS_KEY, "1");
    window.sessionStorage.setItem("kovil.visits.session", "1");
    render(<AddToHomePrompt labels={labels} />);
    expect(window.localStorage.getItem(VISITS_KEY)).toBe("1");
    expect(screen.queryByRole("complementary")).toBeNull();
  });

  it("links to the full add-to-home screen so the page is reachable", () => {
    window.localStorage.setItem(VISITS_KEY, "1");
    render(<AddToHomePrompt labels={labels} />);
    expect(screen.getByRole("link", { name: "See all steps" }).getAttribute("href")).toBe("/en/add-to-home");
  });
});
