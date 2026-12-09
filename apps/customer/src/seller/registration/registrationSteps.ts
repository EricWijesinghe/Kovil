import type { ComponentType } from "react";
import { BasicsRegStep } from "./BasicsRegStep";
import { CategoryBrandRegStep } from "./CategoryBrandRegStep";
import { ExposureRegStep } from "./ExposureRegStep";
import { cosmeticErrors, imageErrors, isCosmeticCategory, type RegDraft } from "./regDraft";
import { ImagesRegStep } from "./ImagesRegStep";
import { CosmeticRegStep } from "./CosmeticRegStep";
import { sizeMeasureErrors } from "./sizeMeasure";
import { SizeMeasureRegStep } from "./SizeMeasureRegStep";
import { TranslationRegStep } from "./TranslationRegStep";
import type { RegStepProps } from "./stepProps";

export interface RegStep {
  id: string;
  /** i18n key for the progress label. */
  labelKey: string;
  Component: ComponentType<RegStepProps>;
  /** Returns i18n error keys under seller.reg.error.*; empty means the step may advance. */
  validate: (d: RegDraft) => string[];
  /** Shown only for categories that carry cosmetics labels (see isCosmeticCategory). */
  cosmeticOnly?: boolean;
}

/**
 * THE step registry: one ordered array. Other tasks (translation, image, size, cosmetics) add their
 * step as one entry here, in order. Keep it a flat list; the shell reads it and nothing else.
 */
export const REG_STEPS: RegStep[] = [
  {
    id: "basics",
    labelKey: "seller.reg.step.basics",
    Component: BasicsRegStep,
    validate: (d) => [
      ...(d.title.trim() === "" ? ["titleRequired"] : []),
      ...(d.priceKrw <= 0 ? ["priceRequired"] : []),
    ],
  },
  {
    id: "categoryBrand",
    labelKey: "seller.reg.step.categoryBrand",
    Component: CategoryBrandRegStep,
    validate: (d) => [
      ...(d.categoryId === "" ? ["categoryRequired"] : []),
      ...(d.brand.trim() === "" ? ["brandRequired"] : []),
    ],
  },
  {
    id: "sizeMeasure",
    labelKey: "seller.reg.step.sizeMeasure",
    Component: SizeMeasureRegStep,
    validate: (d) => sizeMeasureErrors(d.sizeChart),
  },
  {
    id: "images",
    labelKey: "seller.reg.step.images",
    Component: ImagesRegStep,
    validate: imageErrors,
  },
  {
    id: "translation",
    labelKey: "seller.reg.step.translation",
    Component: TranslationRegStep,
    validate: () => [],
  },
  {
    id: "cosmetic",
    labelKey: "seller.reg.step.cosmetic",
    Component: CosmeticRegStep,
    validate: cosmeticErrors,
    cosmeticOnly: true,
  },
  {
    id: "exposure",
    labelKey: "seller.reg.step.exposure",
    Component: ExposureRegStep,
    validate: () => [],
  },
];

/** The steps this draft goes through: the cosmetics step is skipped for non-cosmetic categories. */
export const stepsFor = (d: RegDraft): RegStep[] =>
  REG_STEPS.filter((step) => !step.cosmeticOnly || isCosmeticCategory(d.categorySlug));
