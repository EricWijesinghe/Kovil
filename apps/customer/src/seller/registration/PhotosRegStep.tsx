import { GlassCard } from "@kovil/ui";
import { PhotosStep } from "../wizard/ProductStepFields";
import type { RegStepProps } from "./stepProps";

/** s-reg-1: representative photos (at least one). Reuses the shared photo editor. */
export function PhotosRegStep({ draft, set }: RegStepProps) {
  return (
    <GlassCard strong>
      <PhotosStep draft={draft} set={set} />
    </GlassCard>
  );
}
