import type { SellerSession } from "../session";
import { attributeBody, buildDraftBody, measurementRows } from "./exposureRules";
import { createSellerProduct, putSellerProductAttributes, submitSellerProduct, type AttributeSpec } from "./registrationApi";
import type { RegDraft } from "./RegistrationContext";
import { uniqueSizes } from "./registrationRules";

export interface RegisterInput {
  readonly session: SellerSession;
  /** Draft with `exposure` already set to the values being submitted. */
  readonly draft: RegDraft;
  /** Labelling attributes of the category; non-empty means a cosmetics-style category with no size chart. */
  readonly specs: readonly AttributeSpec[];
  /** Called as soon as the draft exists, so a later failure retries without creating a second draft. */
  readonly onCreated: (productId: string) => void;
}

/** Create the draft (once), write labelling attributes if any, then submit. Errors propagate to the caller. */
export async function registerProduct({ session, draft, specs, onCreated }: RegisterInput): Promise<string> {
  const cosmetic = specs.length > 0;
  const sizeChart = cosmetic ? [] : measurementRows(uniqueSizes(draft.variants), draft.measures);
  let productId = draft.productId;
  if (productId === null) {
    const created = await createSellerProduct(session, buildDraftBody(draft, draft.exposure, sizeChart));
    productId = created.id;
    onCreated(productId);
  }
  if (cosmetic) await putSellerProductAttributes(session, productId, attributeBody(specs, draft.attributes));
  await submitSellerProduct(session, productId);
  return productId;
}
