import { describe, expect, it } from "vitest";
import en from "@kovil/i18n/locales/en.json";
import ko from "@kovil/i18n/locales/ko.json";
import { FREQUENT_REPLY_IDS } from "./chat";
import { REJECT_PRESET_IDS } from "./returns";

const lookup = (dict: object, key: string): unknown =>
  key.split(".").reduce<unknown>((node, part) => (node && typeof node === "object" ? (node as Record<string, unknown>)[part] : undefined), dict);

/** Keys the seller chat and claim screens render; a missing key shows raw text to the seller. */
const screenKeys = [
  "sellerChat.title", "sellerChat.empty", "sellerChat.composeLabel", "sellerChat.send", "sellerChat.listTitle",
  "sellerChat.listEmpty", "sellerChat.open", "sellerChat.unread", "sellerChat.errors.bodyRequired", "sellerChat.errors.bodyTooLong",
  "sellerOps.claim.summary", "sellerOps.claim.reason", "sellerOps.claim.resolution", "sellerOps.claim.quantity",
  "sellerOps.claim.awaitingReturn", "sellerOps.reject.quickReasons", "sellerOps.reject.helpNotice",
  "sellerOps.reject.helpRequested", "sellerOps.reject.rejectedBy", "sellerOps.errors.reasonRequired",
  ...FREQUENT_REPLY_IDS.flatMap((id) => [`sellerChat.chip.${id}`, `sellerChat.reply.${id}`]),
  ...REJECT_PRESET_IDS.map((id) => `sellerOps.reject.preset.${id}`),
];

describe("seller chat and claim copy", () => {
  it.each(screenKeys)("has %s in en and ko", (key) => {
    expect(typeof lookup(en, key)).toBe("string");
    expect(typeof lookup(ko, key)).toBe("string");
  });

  it("keeps the claim reason wording the e2e flow expects", () => {
    expect(lookup(en, "sellerOps.errors.reasonRequired")).toBe("Enter a reason to continue.");
  });
});
