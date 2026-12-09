import { beforeEach, describe, expect, it } from "vitest";
import { clearSellerDraft, readSellerDraft, saveSellerDraft } from "./draftStore";
import { emptyOnboarding } from "./onboarding";

describe("seller application draft (임시 저장)", () => {
  beforeEach(() => clearSellerDraft());

  it("returns null when nothing was saved", () => {
    expect(readSellerDraft()).toBeNull();
  });

  it("round-trips a saved form and fills keys added since", () => {
    saveSellerDraft({ ...emptyOnboarding, displayName: "KOVIL Shop", integrationSolution: "SABANGNET" });

    expect(readSellerDraft()).toMatchObject({ displayName: "KOVIL Shop", integrationSolution: "SABANGNET" });
  });

  it("clears the draft after submission", () => {
    saveSellerDraft(emptyOnboarding);
    clearSellerDraft();

    expect(readSellerDraft()).toBeNull();
  });
});
