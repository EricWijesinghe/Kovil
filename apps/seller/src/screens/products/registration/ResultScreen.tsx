import { Link, Navigate, useNavigate } from "@tanstack/react-router";
import { buyerProductUrl, WEB_ORIGIN } from "../../../config";
import { useRegistration } from "../../../registration/RegistrationContext";
import { fixStep, reasonKey, shortProductNo, type RejectionReason } from "../../../registration/resultRules";
import { useCategorySchema } from "../../../registration/useRegSave";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";
import { Icon } from "../../../ui/Icon";
import { PageFrame } from "../../../ui/PageFrame";
import { Panel } from "../../../ui/Panel";

const STEP_PATH = ["/products/new", "/products/new/2", "/products/new/3", "/products/new/4", "/products/new/5", "/products/new/6"] as const;

/**
 * Prototype s-reg-done (S-12, S-13): passing the automatic check means the product is on sale now;
 * failing lists every reason and one button to the step that fixes the first. The draft stays in memory.
 */
export function ResultScreen() {
  const { t } = useT();
  const { draft } = useRegistration();
  const outcome = draft.outcome;
  if (outcome === null) return <Navigate to="/products" />;
  return (
    <PageFrame title={t("registration.title")}>
      <Panel>
        <div className="flex flex-col items-center gap-2 py-8 text-center">
          {outcome.kind === "live" ? <Live productId={outcome.productId} title={outcome.title} /> : <Rejected reasons={outcome.reasons} />}
        </div>
      </Panel>
    </PageFrame>
  );
}

function Live({ productId, title }: { readonly productId: string; readonly title: string }) {
  const { t } = useT();
  return (
    <>
      <span className="text-[#12B76A]">
        <Icon name="checkc" size={44} />
      </span>
      <h2 className="m-0 text-lg font-bold">{t("registration.result.liveTitle")}</h2>
      <p className="m-0 text-sm text-dim">
        {title} · {shortProductNo(productId)}
      </p>
      <div className="mt-4 flex justify-center gap-2">
        <Link to="/products" className="inline-flex h-10 items-center rounded-[10px] border border-[#cccccc] bg-white px-4 text-sm font-bold">
          {t("registration.result.toList")}
        </Link>
        {WEB_ORIGIN !== null && (
          <a href={buyerProductUrl(WEB_ORIGIN, productId)} target="_blank" rel="noreferrer" className="inline-flex h-10 items-center rounded-[10px] bg-ink px-4 text-sm font-bold text-white">
            {t("registration.result.viewAsBuyer")}
          </a>
        )}
      </div>
    </>
  );
}

function Rejected({ reasons }: { readonly reasons: readonly RejectionReason[] }) {
  const { t, locale } = useT();
  const navigate = useNavigate();
  const { draft, update } = useRegistration();
  const schema = useCategorySchema(draft.basic.categorySlug);
  const step = fixStep(reasons);
  const labelOf = (key: string): string => {
    const spec = schema.data?.attributes.find((a) => a.key === key);
    return spec === undefined ? key : locale === "ko" ? spec.label.ko : spec.label.en;
  };
  const fix = () => {
    update({ outcome: null });
    void navigate({ to: STEP_PATH[step - 1] ?? "/products/new" });
  };

  return (
    <>
      <span className="text-[#F04438]">
        <Icon name="alert" size={44} />
      </span>
      <h2 className="m-0 text-lg font-bold">{t("registration.result.rejectedTitle")}</h2>
      <ul className="m-0 mt-2 flex list-none flex-col gap-1.5 p-0 text-left text-sm">
        {reasons.map((reason, index) => {
          const key = reasonKey(reason);
          return (
            <li key={`${reason.code}-${index}`}>
              <b className="mr-2">{t(`registration.result.reason.${key}.label`)}</b>
              {t(`registration.result.reason.${key}.text`, { detail: key === "LABEL_MISSING" ? labelOf(reason.detail) : reason.detail })}
            </li>
          );
        })}
      </ul>
      <div className="mt-4 flex justify-center">
        <Button onClick={fix}>{t(`registration.result.fix.${step}`)}</Button>
      </div>
    </>
  );
}
