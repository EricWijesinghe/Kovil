import { GlassCard } from "@kovil/ui";
import { VariantsStep } from "../wizard/VariantStepFields";
import type { RegStepProps } from "./stepProps";

/** s-reg-2: size and colour options with stock (at least one combination). Reuses the shared axis editor. */
export function OptionsRegStep({ draft, set }: RegStepProps) {
  return (
    <GlassCard strong>
      <VariantsStep draft={draft} set={set} />
    </GlassCard>
  );
}
