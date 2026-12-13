import type { ReactNode } from "react";
import { Outlet } from "@tanstack/react-router";
import { RegistrationProvider, type RegDraft } from "../../../registration/RegistrationContext";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";
import { PageFrame } from "../../../ui/PageFrame";
import { SaveDraftButton } from "./SaveDraftButton";

/** Pathless layout for /products/new so the draft survives moves between steps. */
export function RegistrationRoute() {
  return (
    <RegistrationProvider>
      <Outlet />
    </RegistrationProvider>
  );
}

export const REG_STEP_KEYS = ["basic", "options", "measure", "images", "translate", "exposure"] as const;

/** Prototype `.pst`: numbered steps with the current one filled. Step 3 is measurements, or labelling for cosmetics. */
export function RegStepBar({ current, labelling }: { readonly current: number; readonly labelling: boolean }) {
  const { t } = useT();
  return (
    <ol className="mb-4 flex flex-wrap gap-2" aria-label={t("registration.stepsLabel")}>
      {REG_STEP_KEYS.map((key, index) => {
        const stepKey = index === 2 && labelling ? "labelling" : key;
        const active = index === current;
        return (
          <li
            key={key}
            aria-current={active ? "step" : undefined}
            className={`rounded-full px-3 py-1.5 text-xs ${active ? "bg-ink font-bold text-white" : "bg-white text-[#666666] border border-rule"}`}
          >
            {index + 1}. {t(`registration.steps.${stepKey}`)}
          </li>
        );
      })}
    </ol>
  );
}

/** Prototype `.pact` footer: previous link on the left, primary action on the right. Pink is not used here. */
export function RegFooter({
  onPrev,
  onNext,
  nextLabel,
  nextDisabled = false,
  saveDraft,
}: {
  readonly onPrev?: (() => void) | undefined;
  readonly onNext: () => void;
  readonly nextLabel?: string;
  readonly nextDisabled?: boolean;
  /** Current inputs as a draft; when given, a 임시저장 button saves them to the server. */
  readonly saveDraft?: () => RegDraft;
}) {
  const { t } = useT();
  return (
    <div className="sticky bottom-0 mt-4 flex items-center justify-between gap-3 border-t border-rule bg-canvas py-3">
      {onPrev !== undefined ? (
        <Button variant="outline" onClick={onPrev}>
          {t("registration.footer.prev")}
        </Button>
      ) : (
        <span />
      )}
      <span className="flex items-center gap-3">
        {saveDraft !== undefined && <SaveDraftButton snapshot={saveDraft} />}
        <Button onClick={onNext} disabled={nextDisabled}>
          {nextLabel ?? t("registration.footer.next")}
        </Button>
      </span>
    </div>
  );
}

export function RegPage({ step, labelling = false, children }: { readonly step: number; readonly labelling?: boolean; readonly children: ReactNode }) {
  const { t } = useT();
  return (
    <PageFrame title={t("registration.title")}>
      <RegStepBar current={step} labelling={labelling} />
      {children}
    </PageFrame>
  );
}
