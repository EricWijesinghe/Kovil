import { createContext, useCallback, useContext, useMemo, useRef, useState, type MutableRefObject, type ReactNode } from "react";
import { EMPTY_EXPOSURE, type RegExposure } from "./exposureRules";
import { EMPTY_BASIC, type RegBasic, type RegMeasure, type RegVariant } from "./registrationRules";
import type { RegOutcome } from "./resultRules";
import { EMPTY_SHIPPING, type RegShipping } from "./shippingRules";

/** Draft kept in memory across /products/new steps. Step 4 saves it to the server (create once, PATCH after) so the translations exist. */
export interface RegDraft {
  readonly basic: RegBasic;
  /** Per-product 발송 기한 and 배송비 from step 1; defaults follow the store settings. */
  readonly shipping: RegShipping;
  readonly variants: readonly RegVariant[];
  readonly measures: Readonly<Record<string, RegMeasure>>;
  readonly attributes: Readonly<Record<string, string>>;
  readonly images: readonly string[];
  readonly exposure: RegExposure;
  /** Set once POST /v1/seller/products succeeds, so a retry after a later failure does not create a second draft. */
  readonly productId: string | null;
  /** Result of the final submit (s-reg-done); null until step 6 submits. */
  readonly outcome: RegOutcome | null;
}

export const EMPTY_DRAFT: RegDraft = {
  basic: EMPTY_BASIC,
  shipping: EMPTY_SHIPPING,
  variants: [],
  measures: {},
  attributes: {},
  images: [],
  exposure: EMPTY_EXPOSURE,
  productId: null,
  outcome: null,
};

type Patch = Partial<RegDraft>;

/**
 * Server-save bookkeeping that must outlive a step: the product id as soon as the create returns, the
 * tail of the save queue (saves run one after another, so the create finishes before any PATCH), and
 * the last image set queued (identical sets are not re-sent, each save re-translates).
 */
export interface SaveSync {
  id: string | null;
  tail: Promise<unknown>;
  lastKey: string | null;
}

interface RegistrationValue {
  readonly draft: RegDraft;
  readonly update: (patch: Patch) => void;
  readonly sync: MutableRefObject<SaveSync>;
}

const RegistrationContext = createContext<RegistrationValue | null>(null);

export function RegistrationProvider({ children }: { readonly children: ReactNode }) {
  const [draft, setDraft] = useState<RegDraft>(EMPTY_DRAFT);
  const update = useCallback((patch: Patch) => setDraft((d) => ({ ...d, ...patch })), []);
  const sync = useRef<SaveSync>({ id: null, tail: Promise.resolve(), lastKey: null });
  const value = useMemo<RegistrationValue>(() => ({ draft, update, sync }), [draft, update]);
  return <RegistrationContext.Provider value={value}>{children}</RegistrationContext.Provider>;
}

export function useRegistration(): RegistrationValue {
  const value = useContext(RegistrationContext);
  if (value === null) throw new Error("useRegistration must be used inside RegistrationProvider");
  return value;
}
