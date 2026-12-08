import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createFlagsApi, type FeatureFlag, type FlagUpdate } from "../api/flags";
import { client } from "../api/instance";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Button, Failed, Field, Loading, Muted, Panel, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";

const flags = createFlagsApi(client);

/** DEVELOPER-only. Kill switch forces a feature off regardless of rollout or targeting. */
export function FlagsScreen() {
  return <Gate min="DEVELOPER" perm="flag:read">{() => <Flags />}</Gate>;
}

function Flags() {
  const q = useQuery({ queryKey: ["feature-flags"], queryFn: () => flags.list() });
  return (
    <>
      <PageTitle>{t("flags.nav")}</PageTitle>
      <Muted>{t("flags.hint")}</Muted>
      <div className="mt-4 flex flex-col gap-3">
        {q.isPending ? <Loading label={t("c.loading")} /> : q.isError ? (
          <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />
        ) : q.data.map((f) => <FlagRow key={f.key} flag={f} />)}
      </div>
    </>
  );
}

const list = (text: string): string[] => text.split(",").map((s) => s.trim()).filter(Boolean);

function FlagRow({ flag }: { flag: FeatureFlag }) {
  const qc = useQueryClient();
  const [draft, setDraft] = useState<FlagUpdate>(() => ({
    enabled: flag.enabled,
    rolloutPct: flag.rolloutPct,
    targetRoles: flag.targetRoles,
    targetLocales: flag.targetLocales,
    killSwitch: flag.killSwitch,
  }));
  const [error, setError] = useState<string>();
  const [check, setCheck] = useState<string>();
  const save = () =>
    flags.save(flag.key, draft).then(
      () => {
        setError(undefined);
        void qc.invalidateQueries({ queryKey: ["feature-flags"] });
      },
      (e: unknown) => setError(errorMessage(e)),
    );
  const runCheck = () =>
    flags.runCheck(flag.key).then(
      (r) => {
        setError(undefined);
        setCheck(r.ok ? t("flags.checkPassed") : t("flags.checkFailed"));
      },
      (e: unknown) => setError(errorMessage(e)),
    );

  return (
    <Panel>
      <div className="flex flex-wrap items-center gap-3">
        <code className="text-ink">{flag.key}</code>
        {draft.killSwitch && <span className="text-danger">{t("flags.killEngaged")}</span>}
      </div>
      <div className="mt-3 grid grid-cols-1 gap-3 md:grid-cols-5">
        <label className="flex items-center gap-2 text-ink">
          <input type="checkbox" checked={draft.enabled} onChange={(e) => setDraft({ ...draft, enabled: e.target.checked })} />
          {t("flags.enabled")}
        </label>
        <Field label={t("flags.rollout")} type="number" min={0} max={100} value={draft.rolloutPct}
          onChange={(e) => setDraft({ ...draft, rolloutPct: Number(e.target.value) })} />
        <Field label={t("flags.roles")} hint={t("flags.listHint")} value={draft.targetRoles.join(", ")}
          onChange={(e) => setDraft({ ...draft, targetRoles: list(e.target.value) })} />
        <Field label={t("flags.locales")} hint={t("flags.listHint")} value={draft.targetLocales.join(", ")}
          onChange={(e) => setDraft({ ...draft, targetLocales: list(e.target.value) })} />
        <label className="flex items-center gap-2 text-ink">
          <input type="checkbox" checked={draft.killSwitch} onChange={(e) => setDraft({ ...draft, killSwitch: e.target.checked })} />
          {t("flags.killSwitch")}
        </label>
      </div>
      {error && <p role="alert" className="mt-2 text-danger">{error}</p>}
      {check && <p role="status" className="mt-2 text-ink">{check}</p>}
      <div className="mt-3 flex flex-wrap gap-2">
        <Button onClick={() => void save()}>{t("flags.save")}</Button>
        <Button onClick={() => void runCheck()}>{t("flags.runCheck")}</Button>
      </div>
    </Panel>
  );
}
