import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { api, client } from "../../api/instance";
import { ApiError } from "../../api/client";
import { errorMessage } from "../../api/errors";
import { useStepUp } from "../../auth/StepUpModal";
import { withStepUp } from "../../auth/stepUp";
import { Gate } from "../../ui/Gate";
import { Failed, Loading, Muted, PageTitle } from "../../ui/primitives";
import { t } from "../../i18n/useT";
import { settingsApi } from "../api/instance";
import { canSetupDirectly, canWrite, errorKeyFor } from "./integrations";
import { createIntegrationsApi, type IntegrationField, type IntegrationVendor, type LastTest } from "./integrationsApi";
import { VendorCard, type ProposeFn } from "./VendorCard";

const integrationsApi = createIntegrationsApi(client);

const listKey = ["integrations", "list"] as const;
const capsKey = ["settings", "caps"] as const;
const changeRequestsKey = ["integrations", "changeRequests"] as const;
const TICK_MS = 30_000;

/** Never surfaces server detail; known problem codes get dedicated copy. */
const friendlyError = (e: unknown): string => {
  const key = e instanceof ApiError ? errorKeyFor(e.code) : null;
  return key ? t(key) : errorMessage(e);
};

const isAlreadyConfigured = (e: unknown): boolean => e instanceof ApiError && e.code === "ALREADY_CONFIGURED";

/** `integrations.<vendor>.<field>` -> vendor id. */
const vendorOf = (key: string): IntegrationVendor => key.split(".")[1] as IntegrationVendor;

/** Entry for `/developer/integrations` and `/settings/integrations`. Keys are DEVELOPER-only. */
export function IntegrationsScreen() {
  return <Gate min="DEVELOPER">{() => <Integrations />}</Gate>;
}

function Integrations() {
  const qc = useQueryClient();
  const list = useQuery({ queryKey: listKey, queryFn: () => integrationsApi.list() });
  const caps = useQuery({ queryKey: capsKey, queryFn: () => settingsApi.capabilities() });
  const writer = (list.data ?? []).some((v) => v.fields.some((f) => canWrite(caps.data ?? {}, f.key)));
  // Change requests are DEVELOPER-only (setting:critical:write); ADMIN never calls it.
  const requests = useQuery({ queryKey: changeRequestsKey, queryFn: () => integrationsApi.changeRequests(), enabled: writer });
  const { prompt, modal } = useStepUp();
  const [now, setNow] = useState(() => Date.now());
  const [tests, setTests] = useState<Partial<Record<IntegrationVendor, LastTest>>>({});
  const [testing, setTesting] = useState<IntegrationVendor | null>(null);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), TICK_MS);
    return () => clearInterval(id);
  }, []);

  if (list.isPending || caps.isPending) return <Loading label={t("c.loading")} />;
  if (list.isError || caps.isError) {
    return <Failed message={friendlyError(list.error ?? caps.error)} retryLabel={t("c.retry")} onRetry={() => void list.refetch()} />;
  }

  const refresh = () => Promise.all([qc.invalidateQueries({ queryKey: listKey }), qc.invalidateQueries({ queryKey: changeRequestsKey })]);

  const run = async (action: () => Promise<string>): Promise<boolean> => {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      setNotice(await action());
      await refresh();
      return true;
    } catch (e) {
      setError(friendlyError(e));
      return false;
    } finally {
      setBusy(false);
    }
  };

  const requestChange = async (field: IntegrationField, value: unknown, idempotencyKey: string) => {
    await withStepUp((token) => integrationsApi.requestChange(field.key, value, idempotencyKey, token), prompt, api.stepUp);
    return t("cc.integrations.notice.requested");
  };

  // Setup card: an empty field saves at once; anything already set (or env-backed) needs a change request.
  const onPropose: ProposeFn = (field, value) => {
    const idempotencyKey = crypto.randomUUID(); // one per click; reused by the step-up retry
    return run(async () => {
      if (!canSetupDirectly(field) || typeof value !== "string" || value === "") {
        return requestChange(field, value, idempotencyKey);
      }
      try {
        await withStepUp((token) => integrationsApi.setup(vendorOf(field.key), field.name, value, token), prompt, api.stepUp);
        return t("cc.integrations.notice.saved");
      } catch (e) {
        if (!isAlreadyConfigured(e)) throw e;
        return requestChange(field, value, idempotencyKey);
      }
    });
  };

  const onApply = (id: string) =>
    void run(async () => {
      await withStepUp((token) => integrationsApi.apply(id, token), prompt, api.stepUp);
      return t("cc.integrations.notice.applied");
    });

  const onTest = async (vendor: IntegrationVendor) => {
    setTesting(vendor);
    setError(null);
    try {
      const res = await integrationsApi.test(vendor);
      setTests((prev) => ({ ...prev, [vendor]: { ok: res.ok, message: res.message, checkedAt: res.checkedAt } }));
      await qc.invalidateQueries({ queryKey: listKey });
    } catch (e) {
      setError(friendlyError(e));
    } finally {
      setTesting(null);
    }
  };

  return (
    <>
      <PageTitle>{t("cc.integrations.title")}</PageTitle>
      <Muted>{t("cc.integrations.hint")}</Muted>
      {notice ? <p role="status" className="mt-3 text-sm">{notice}</p> : null}
      {error ? <p role="alert" className="mt-3 text-sm text-danger">{error}</p> : null}
      {requests.isError ? <p role="alert" className="mt-3 text-sm text-danger">{friendlyError(requests.error)}</p> : null}
      <div className="mt-4 grid gap-4 xl:grid-cols-2">
        {list.data.map((v) => (
          <VendorCard
            key={v.vendor}
            vendor={v}
            caps={caps.data ?? {}}
            pending={requests.data ?? []}
            now={now}
            testResult={tests[v.vendor] ?? null}
            testing={testing === v.vendor}
            busy={busy}
            onTest={() => void onTest(v.vendor)}
            onPropose={onPropose}
            onApply={onApply}
          />
        ))}
      </div>
      {modal}
    </>
  );
}
