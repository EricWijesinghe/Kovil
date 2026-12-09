import type { ComponentType } from "react";
import { BasicsRegStep } from "./BasicsRegStep";
import { CategoryBrandRegStep } from "./CategoryBrandRegStep";
import { ExposureRegStep } from "./ExposureRegStep";
import { ImageTranslationRegStep } from "./ImageTranslationRegStep";
import { cosmeticErrors, isCosmeticCategory, optionErrors, photoRegErrors, type RegDraft } from "./regDraft";
import { OptionsRegStep } from "./OptionsRegStep";
import { PhotosRegStep } from "./PhotosRegStep";
import { CosmeticRegStep } from "./CosmeticRegStep";
import { colorErrors, sizeMeasureErrors } from "./sizeMeasure";
import { SizeMeasureRegStep } from "./SizeMeasureRegStep";
import type { RegStepProps } from "./stepProps";
import { TranslationPreviewRegStep } from "./TranslationPreviewRegStep";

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
    id: "photos",
    labelKey: "seller.reg.step.photos",
    Component: PhotosRegStep,
    validate: photoRegErrors,
  },
  {
    id: "options",
    labelKey: "seller.reg.step.options",
    Component: OptionsRegStep,
    validate: optionErrors,
  },
  {
    id: "sizeMeasure",
    labelKey: "seller.reg.step.sizeMeasure",
    Component: SizeMeasureRegStep,
    validate: (d) => [...sizeMeasureErrors(d.sizeChart), ...colorErrors(d.colorCode, d.colorName)],
  },
  {
    id: "imageTranslation",
    labelKey: "seller.reg.step.imageTranslation",
    Component: ImageTranslationRegStep,
    validate: () => [],
  },
  {
    id: "translationPreview",
    labelKey: "seller.reg.step.translationPreview",
    Component: TranslationPreviewRegStep,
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
