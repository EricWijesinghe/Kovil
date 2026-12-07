import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createFraudApi } from "../api/fraud";
import { defaultBriefDay } from "../fraud/fraudRules";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Failed, Loading, PageTitle, Panel } from "../ui/primitives";

const fraudApi = createFraudApi(createApiClient(env, navigator.language));

export function OpsBriefScreen() {
  return <Gate min="ADMIN">{() => <OpsBriefView />}</Gate>;
}

function OpsBriefView() {
  const [day, setDay] = useState(defaultBriefDay());
  const brief = useQuery({ queryKey: ["ops-brief", day], queryFn: () => fraudApi.brief(day) });

  return (
    <>
      <PageTitle>{t("ops.title")}</PageTitle>
      <label className="mb-4 flex flex-col text-sm">
        {t("ops.day")}
        <input type="date" aria-label={t("ops.day")} value={day} onChange={(e) => setDay(e.target.value)} className="rounded bg-white/10 p-2" />
      </label>
      {brief.isPending ? <Loading label={t("c.loading")} /> : null}
      {brief.isError ? <Failed message={errorMessage(brief.error)} retryLabel={t("c.retry")} onRetry={() => void brief.refetch()} /> : null}
      {brief.data ? (
        <Panel className="flex flex-col gap-2 text-sm">
          <p>{brief.data.summary}</p>
          <p className="text-white/[0.6]">{t("ops.source", { source: brief.data.source })}</p>
        </Panel>
      ) : null}
    </>
  );
}
