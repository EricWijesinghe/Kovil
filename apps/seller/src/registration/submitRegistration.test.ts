import { beforeEach, describe, expect, it, vi } from "vitest";
import { SellerApiError } from "../apiError";
import type { SellerSession } from "../session";
import { EMPTY_EXPOSURE } from "./exposureRules";
import * as api from "./registrationApi";
import { EMPTY_DRAFT, type RegDraft } from "./RegistrationContext";
import { registerProduct, saveDraft } from "./submitRegistration";

vi.mock("./registrationApi", () => ({
  createSellerProduct: vi.fn(),
  patchSellerProduct: vi.fn(),
  putSellerProductAttributes: vi.fn(),
  submitSellerProduct: vi.fn(),
}));

const session = { accessToken: "t" } as unknown as SellerSession;
const draft: RegDraft = {
  ...EMPTY_DRAFT,
  basic: { title: "울 자켓", brand: "디어민", categoryId: "c3", categorySlug: "jacket", categoryPath: "", priceKrw: "64400", description: "" },
  variants: [{ size: "55", color: "블랙", stock: "12" }],
  measures: { "55": { chestCm: "56", waistCm: "", lengthCm: "58" } },
  exposure: { picks: { ...EMPTY_EXPOSURE.picks, season: ["winter"] }, tags: "#울자켓" },
};
const clothing = [{ key: "style", required: false, valueType: "TEXT_LIST", enumValues: [], label: { en: "Style", ko: "스타일" }, legalBasis: null }] as const;

beforeEach(() => {
  vi.mocked(api.createSellerProduct).mockReset().mockResolvedValue({ id: "p1" } as never);
  vi.mocked(api.patchSellerProduct).mockReset().mockResolvedValue({ id: "p1" } as never);
  vi.mocked(api.putSellerProductAttributes).mockReset().mockResolvedValue(undefined);
  vi.mocked(api.submitSellerProduct).mockReset().mockResolvedValue({ id: "p1", title: "울 자켓" } as never);
});

describe("saveDraft", () => {
  it("creates once with the size chart and reports the id", async () => {
    const onCreated = vi.fn();
    await expect(saveDraft({ session, draft, specs: clothing, onCreated })).resolves.toBe("p1");
    expect(onCreated).toHaveBeenCalledWith("p1");
    expect(vi.mocked(api.createSellerProduct).mock.calls[0]?.[1]).toMatchObject({ categoryId: "c3", priceKrw: 64400, sizeChart: [{ size: "55", chestCm: 56, lengthCm: 58 }] });
  });

  it("PATCHes an existing draft including a changed category", async () => {
    await saveDraft({ session, draft: { ...draft, productId: "p1", basic: { ...draft.basic, categoryId: "c9" } }, specs: clothing, onCreated: vi.fn() });
    expect(api.createSellerProduct).not.toHaveBeenCalled();
    expect(vi.mocked(api.patchSellerProduct).mock.calls[0]?.[2]).toMatchObject({ categoryId: "c9" });
  });
});

describe("registerProduct", () => {
  it("writes exposure attributes, submits and reports the live product", async () => {
    const outcome = await registerProduct({ session, draft: { ...draft, productId: "p1" }, specs: clothing, onCreated: vi.fn() });
    expect(api.putSellerProductAttributes).toHaveBeenCalledWith(session, "p1", { season: ["winter"], tags: ["울자켓"] });
    expect(outcome).toEqual({ kind: "live", productId: "p1", title: "울 자켓" });
  });

  it("turns an automatic-check refusal into a rejected outcome with every reason", async () => {
    vi.mocked(api.submitSellerProduct).mockRejectedValue(new SellerApiError(422, "AUTO_CHECK_FAILED", "PROHIBITED_WORD:완치,MISSING_IMAGE"));
    const outcome = await registerProduct({ session, draft: { ...draft, productId: "p1" }, specs: clothing, onCreated: vi.fn() });
    expect(outcome).toEqual({
      kind: "rejected",
      reasons: [
        { code: "PROHIBITED_WORD", detail: "완치" },
        { code: "MISSING_IMAGE", detail: "" },
      ],
    });
  });

  it("lets any other failure reach the caller", async () => {
    vi.mocked(api.submitSellerProduct).mockRejectedValue(new SellerApiError(500, "INTERNAL"));
    await expect(registerProduct({ session, draft: { ...draft, productId: "p1" }, specs: clothing, onCreated: vi.fn() })).rejects.toThrow("INTERNAL");
  });
});
