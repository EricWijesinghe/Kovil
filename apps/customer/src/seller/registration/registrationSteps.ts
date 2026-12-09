import type { ComponentType } from "react";
import { BasicsRegStep } from "./BasicsRegStep";
import { CategoryBrandRegStep } from "./CategoryBrandRegStep";
import { ExposureRegStep } from "./ExposureRegStep";
import { ImageTranslationRegStep } from "./ImageTranslationRegStep";
import type { RegDraft } from "./regDraft";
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
    id: "exposure",
    labelKey: "seller.reg.step.exposure",
    Component: ExposureRegStep,
    validate: () => [],
  },
];
