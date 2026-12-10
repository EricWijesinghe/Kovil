import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from "react";
import { EMPTY_BASIC, type RegBasic, type RegMeasure, type RegVariant } from "./registrationRules";

/** Draft kept in memory across /products/new steps; nothing is written to the server until the final step. */
export interface RegDraft {
  readonly basic: RegBasic;
  readonly variants: readonly RegVariant[];
  readonly measures: Readonly<Record<string, RegMeasure>>;
  readonly attributes: Readonly<Record<string, string>>;
}

export const EMPTY_DRAFT: RegDraft = { basic: EMPTY_BASIC, variants: [], measures: {}, attributes: {} };

interface RegistrationValue {
  readonly draft: RegDraft;
  readonly setBasic: (basic: RegBasic) => void;
  readonly setVariants: (variants: readonly RegVariant[]) => void;
  readonly setMeasures: (measures: Readonly<Record<string, RegMeasure>>) => void;
  readonly setAttributes: (attributes: Readonly<Record<string, string>>) => void;
}

const RegistrationContext = createContext<RegistrationValue | null>(null);

export function RegistrationProvider({ children }: { readonly children: ReactNode }) {
  const [draft, setDraft] = useState<RegDraft>(EMPTY_DRAFT);

  const setBasic = useCallback((basic: RegBasic) => setDraft((d) => ({ ...d, basic })), []);
  const setVariants = useCallback((variants: readonly RegVariant[]) => setDraft((d) => ({ ...d, variants })), []);
  const setMeasures = useCallback((measures: Readonly<Record<string, RegMeasure>>) => setDraft((d) => ({ ...d, measures })), []);
  const setAttributes = useCallback((attributes: Readonly<Record<string, string>>) => setDraft((d) => ({ ...d, attributes })), []);

  const value = useMemo<RegistrationValue>(
    () => ({ draft, setBasic, setVariants, setMeasures, setAttributes }),
    [draft, setBasic, setVariants, setMeasures, setAttributes],
  );

  return <RegistrationContext.Provider value={value}>{children}</RegistrationContext.Provider>;
}

export function useRegistration(): RegistrationValue {
  const value = useContext(RegistrationContext);
  if (value === null) throw new Error("useRegistration must be used inside RegistrationProvider");
  return value;
}
