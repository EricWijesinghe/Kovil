import type { SellerSession } from "../session";
import { attributeBody, buildDraftBody, exposureAttributes, labellingSpecs, measurementRows } from "./exposureRules";
import { createSellerProduct, patchSellerProduct, putSellerProductAttributes, submitSellerProduct, type AttributeSpec } from "./registrationApi";
import type { RegDraft } from "./RegistrationContext";
import { uniqueSizes } from "./registrationRules";
import { rejectionFrom, type RegOutcome } from "./resultRules";

export interface SaveInput {
  readonly session: SellerSession;
  readonly draft: RegDraft;
  /** Category attribute schema; labelling categories (cosmetics) carry no size chart. */
  readonly specs: readonly AttributeSpec[];
  /** Called as soon as the draft exists, so a later failure retries without creating a second draft. */
  readonly onCreated: (productId: string) => void;
}

/** Draft body for the current inputs. The PATCH contract has no categoryId, so it is sent on create only. */
function draftBody(draft: RegDraft, specs: readonly AttributeSpec[]) {
  const cosmetic = labellingSpecs(specs).length > 0;
  const sizeChart = cosmetic ? [] : measurementRows(uniqueSizes(draft.variants), draft.measures);
  return buildDraftBody(draft, sizeChart);
}

function withoutCategory<T extends { readonly categoryId: string }>(body: T): Omit<T, "categoryId"> {
  return Object.fromEntries(Object.entries(body).filter(([key]) => key !== "categoryId")) as Omit<T, "categoryId">;
}

/**
 * Saves the in-memory draft to the catalog: creates the DRAFT once, PATCHes it afterwards. The server
 * translates title, description and images on save, which steps 4 and 5 then show. Returns the id.
 */
export async function saveDraft({ session, draft, specs, onCreated }: SaveInput): Promise<string> {
  const body = draftBody(draft, specs);
  if (draft.productId !== null) {
    await patchSellerProduct(session, draft.productId, withoutCategory(body));
    return draft.productId;
  }
  const created = await createSellerProduct(session, body);
  onCreated(created.id);
  return created.id;
}

/**
 * Final step: save the draft, write exposure and labelling attributes in one PUT (it replaces the map),
 * then submit. A refusal by the automatic check comes back as a rejected outcome; other errors propagate.
 */
export async function registerProduct(input: SaveInput): Promise<RegOutcome> {
  const { session, draft, specs } = input;
  const productId = await saveDraft(input);
  const attributes = { ...attributeBody(labellingSpecs(specs), draft.attributes), ...exposureAttributes(draft.exposure) };
  await putSellerProductAttributes(session, productId, attributes);
  try {
    const product = await submitSellerProduct(session, productId);
    return { kind: "live", productId, title: product.title };
  } catch (error) {
    const reasons = rejectionFrom(error);
    if (reasons === null) throw error;
    return { kind: "rejected", reasons };
  }
}
