import { useState } from "react";
import { useRegistration, type RegDraft } from "../../../registration/RegistrationContext";
import { basicProblem } from "../../../registration/registrationRules";
import { shippingProblem } from "../../../registration/shippingRules";
import { useSaveDraft } from "../../../registration/useRegSave";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";

type SaveState = "idle" | "saving" | "saved" | "invalid" | "failed";

/**
 * "임시저장": writes the current step's inputs to the server as a DRAFT (create once, PATCH after) so the
 * seller can reopen it later from the product list. Needs step 1 complete, since the server requires it.
 */
export function SaveDraftButton({ snapshot }: { readonly snapshot: () => RegDraft }) {
  const { t } = useT();
  const { update, sync } = useRegistration();
  const { save, ready } = useSaveDraft();
  const [state, setState] = useState<SaveState>("idle");

  const run = () => {
    const draft = snapshot();
    if (basicProblem(draft.basic) !== null || shippingProblem(draft.shipping) !== null) {
      setState("invalid");
      return;
    }
    setState("saving");
    update(draft);
    const queued = sync.current.tail.then(async () => {
      try {
        const id = await save({ ...draft, productId: sync.current.id ?? draft.productId });
        sync.current.id = id;
        update({ productId: id });
        setState("saved");
      } catch {
        setState("failed");
      }
    });
    sync.current.tail = queued;
  };

  return (
    <span className="flex items-center gap-2">
      {state !== "idle" && state !== "saving" && (
        <span role={state === "saved" ? "status" : "alert"} className={`text-xs ${state === "saved" ? "text-[#666666]" : "text-[#D92D20]"}`}>
          {t(`registration.saveDraft.${state}`)}
        </span>
      )}
      <Button variant="outline" onClick={run} disabled={!ready || state === "saving"}>
        {state === "saving" ? t("registration.saveDraft.saving") : t("registration.saveDraft.label")}
      </Button>
    </span>
  );
}
