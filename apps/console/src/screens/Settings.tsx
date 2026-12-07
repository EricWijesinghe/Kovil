import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { isChangeRequest } from "../api/admin";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { Me, SettingItem } from "../api/types";
import { useStepUp } from "../auth/StepUpModal";
import { withStepUp } from "../auth/stepUp";
import { visibleSettings } from "../auth/settingsPolicy";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Field, Loading, Muted, Panel, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";

export function SettingsScreen() {
  return <Gate min="ADMIN">{(me) => <Settings me={me} />}</Gate>;
}

function Settings({ me }: { me: Me }) {
  const q = useQuery({ queryKey: ["settings"], queryFn: () => api.settings() });
  return (
    <>
      <PageTitle>{t("o.settings")}</PageTitle>
      <Muted>{t("cn.settingsHint")}</Muted>
      <div className="mt-4 flex flex-col gap-3">
        {q.isPending ? <Loading label={t("c.loading")} /> : q.isError ? (
          <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />
        ) : visibleSettings(me.role, q.data).map((s) => <SettingRow key={`${s.key}:${display(s.value)}`} s={s} />)}
      </div>
    </>
  );
}

const display = (v: unknown): string => (typeof v === "string" ? v : JSON.stringify(v));

function SettingRow({ s }: { s: SettingItem }) {
  const qc = useQueryClient();
  const current = display(s.value);
  const [value, setValue] = useState(current);
  const [error, setError] = useState<string>();
  const [pendingAt, setPendingAt] = useState<string>();
  const { prompt, modal } = useStepUp();
  const save = () =>
    withStepUp((token) => api.saveSetting(s.key, value, token), prompt, api.stepUp).then(
      (res) => {
        setError(undefined);
        // 202: critical change queued behind the 24 h cooldown (applicableAt).
        setPendingAt(isChangeRequest(res) ? res.applicableAt : undefined);
        void qc.invalidateQueries({ queryKey: ["settings"] });
      },
      (e: unknown) => setError(errorMessage(e)),
    );
  return (
    <Panel strong className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center gap-2">
        <span className="font-mono text-sm">{s.key}</span>
        {s.critical ? <Badge label={t("o.critical")} tone="danger" /> : null}
      </div>
      <Field label={s.key} value={value} onChange={(e) => setValue(e.target.value)} autoCapitalize="none" autoCorrect="off" />
      {pendingAt ? <p role="status" className="text-sm">{pendingAt.slice(0, 19).replace("T", " ")}</p> : null}
      {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
      {modal}
      {value !== current ? <Button onClick={() => void save()}>{t("cn.save")}</Button> : null}
    </Panel>
  );
}
