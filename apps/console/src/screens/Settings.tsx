import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { Me, SettingItem } from "../api/types";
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
        ) : visibleSettings(me.role, q.data).map((s) => <SettingRow key={`${s.key}:${s.value}`} s={s} />)}
      </div>
    </>
  );
}

function SettingRow({ s }: { s: SettingItem }) {
  const qc = useQueryClient();
  const [value, setValue] = useState(s.value);
  const [error, setError] = useState<string>();
  const save = () =>
    api.saveSetting(s.key, value).then(
      () => { setError(undefined); void qc.invalidateQueries({ queryKey: ["settings"] }); },
      (e: unknown) => setError(errorMessage(e)),
    );
  return (
    <Panel strong className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center gap-2">
        <span className="font-mono text-sm">{s.key}</span>
        {s.critical ? <Badge label={t("o.critical")} tone="danger" /> : null}
      </div>
      <Field label={s.key} value={value} onChange={(e) => setValue(e.target.value)} autoCapitalize="none" autoCorrect="off" />
      {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
      {value !== s.value ? <Button onClick={() => void save()}>{t("cn.save")}</Button> : null}
    </Panel>
  );
}
