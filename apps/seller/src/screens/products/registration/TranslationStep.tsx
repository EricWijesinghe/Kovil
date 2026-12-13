import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Navigate, useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { useAuth } from "../../../auth";
import { parseWholeNumber } from "../../../productRules";
import { useRegistration } from "../../../registration/RegistrationContext";
import { REG_TITLE_MAX } from "../../../registration/registrationRules";
import { getTranslation, patchTranslationTitle } from "../../../registration/translationApi";
import { displayedDescription, displayedTitle, titlePatch, workerRefresh, type TranslationView } from "../../../registration/translationRules";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";
import { Field, TextInput } from "../../../ui/Field";
import { Panel } from "../../../ui/Panel";
import { RegFooter, RegPage } from "./RegistrationLayout";

/** Prototype s-reg-5 (S-09, S-06): Korean name, struck-through machine English, the seller's English edit (wins), description preview, buyer preview. */
export function TranslationStep() {
  const { draft } = useRegistration();
  if (draft.productId === null) return <Navigate to="/products/new/4" />;
  return <TranslationReview productId={draft.productId} />;
}

function TranslationReview({ productId }: { readonly productId: string }) {
  const { t } = useT();
  const { session } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const key = ["seller", "translation", productId] as const;
  const view = useQuery({
    queryKey: key,
    queryFn: () => getTranslation(session!, productId),
    enabled: session !== null,
    // The machine text arrives from the translation worker shortly after the save.
    refetchInterval: (query) => workerRefresh(query.state.data?.titleAuto === null, query.state.dataUpdateCount),
    // Always read fresh on entry: step 4 just re-saved the draft, and a cached view would seed the edit box with old text.
    gcTime: 0,
  });
  const save = useMutation({
    mutationFn: (title: string) => patchTranslationTitle(session!, productId, title),
    onSuccess: (next) => queryClient.setQueryData(key, next),
  });

  if (view.isError && view.data === undefined) {
    return (
      <RegPage step={4}>
        <div role="alert" className="flex items-center gap-3 text-sm text-[#D92D20]">
          {t("registration.translation.loadError")}
          <Button variant="outline" size="sm" onClick={() => void view.refetch()}>
            {t("common.retry")}
          </Button>
        </div>
      </RegPage>
    );
  }
  if (view.data === undefined || (view.isFetching && view.dataUpdatedAt === 0)) {
    return (
      <RegPage step={4}>
        <p className="text-sm text-dim">{t("common.loading")}</p>
      </RegPage>
    );
  }
  return (
    <TranslationForm
      key={view.data.titleSource}
      view={view.data}
      busy={save.isPending}
      failed={save.isError}
      onPrev={() => void navigate({ to: "/products/new/4" })}
      onNext={(input) => {
        const patch = titlePatch(view.data, input);
        if (patch === null) return void navigate({ to: "/products/new/6" });
        save.mutate(patch, { onSuccess: () => void navigate({ to: "/products/new/6" }) });
      }}
    />
  );
}

interface FormProps {
  readonly view: TranslationView;
  readonly busy: boolean;
  readonly failed: boolean;
  readonly onPrev: () => void;
  readonly onNext: (input: string) => void;
}

function TranslationForm({ view, busy, failed, onPrev, onNext }: FormProps) {
  const { t } = useT();
  const { draft } = useRegistration();
  const [edited, setEdited] = useState(view.titleEdited ?? view.titleAuto ?? "");
  const previewTitle = edited.trim() === "" ? displayedTitle({ ...view, titleEdited: null }) : edited.trim();
  const price = parseWholeNumber(draft.basic.priceKrw) ?? 0;
  const cover = draft.images[0];

  return (
    <RegPage step={4}>
      <div className="grid grid-cols-[1fr_320px] gap-4">
        <Panel title={t("registration.translation.resultTitle")}>
          <Field label={t("registration.translation.titleKo")}>
            <TextInput value={view.titleSource} readOnly />
          </Field>
          <Field label={t("registration.translation.titleAuto")}>
            <p className="m-0 min-h-10 rounded-[10px] border border-[#eeeeee] px-3 py-2.5 text-sm text-[#999999]">
              {view.titleAuto === null ? t("registration.translation.autoPending") : <s>{view.titleAuto}</s>}
            </p>
          </Field>
          <Field label={t("registration.translation.titleEdited")} hint={t("registration.translation.titleEditedHelp")}>
            <TextInput value={edited} maxLength={REG_TITLE_MAX} onChange={(e) => setEdited(e.target.value)} />
          </Field>
          <Field label={t("registration.translation.descriptionPreview")}>
            <p className="m-0 whitespace-pre-wrap rounded-[10px] border border-[#eeeeee] px-3 py-2.5 text-sm">{displayedDescription(view) || "—"}</p>
          </Field>
          {failed && (
            <p role="alert" className="m-0 text-sm text-[#D92D20]">
              {t("registration.translation.saveError")}
            </p>
          )}
        </Panel>
        <Panel title={t("registration.translation.previewTitle")}>
          <div className="flex flex-col gap-1">
            {cover !== undefined && <img src={cover} alt="" className="aspect-[3/4] w-full rounded object-cover" />}
            {draft.basic.brand.trim() !== "" && <small className="text-xs text-dim">{draft.basic.brand.trim()}</small>}
            <b className="text-sm">{previewTitle}</b>
            <span className="text-sm font-bold">₩{price.toLocaleString("ko-KR")}</span>
          </div>
        </Panel>
      </div>
      <RegFooter onPrev={onPrev} onNext={() => onNext(edited)} nextDisabled={busy} />
    </RegPage>
  );
}
