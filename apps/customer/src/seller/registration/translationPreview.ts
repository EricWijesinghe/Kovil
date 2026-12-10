import type { TranslationView } from "../wizard/sellerApi";

/** The English name the buyer sees: the seller edit when present, else the machine text, else Korean. */
export const displayedTitle = (view: Pick<TranslationView, "titleSource" | "titleAuto" | "titleEdited">): string =>
  view.titleEdited ?? view.titleAuto ?? view.titleSource;

/** The description preview (read only in the MVP): seller edit, else machine text, else Korean. */
export const displayedDescription = (
  view: Pick<TranslationView, "descriptionSource" | "descriptionAuto" | "descriptionEdited">,
): string => view.descriptionEdited ?? view.descriptionAuto ?? view.descriptionSource ?? "";
