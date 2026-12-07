import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { useSearch } from "@tanstack/react-router";
import { api } from "../../api/instance";
import { errorMessage } from "../../api/errors";
import { useStepUp } from "../../auth/StepUpModal";
import { withStepUp } from "../../auth/stepUp";
import { Button, Failed, Loading, Muted, PageTitle } from "../../ui/primitives";
import { t } from "../../i18n/useT";
import { settingsApi } from "../api/instance";
import type { ChangeSet, DiffEntry, ScheduleEntry } from "../api/types";
import { DiffPreview, HistoryDrawer, SaveBar, ScheduleList, SchemaForm, valueOf, type ScheduleValue } from "../framework";
import { changedEntries, draftErrors, hasChanges } from "../framework/draft";
import type { Capabilities, SettingSpec } from "../schema/types";
import { ThemePreview, themeBadges } from "./ThemePreview";
import { canSave } from "./contrast";

const registryKey = ["settings", "registry"] as const;
const capsKey = ["settings", "caps"] as const;
const schedulesKey = ["settings", "schedules"] as const;

/** One settings category (spec 2.x): schema-driven fields, diff review, schedule, history. */
export function CategoryScreen({ group }: { group: string }) {
  const qc = useQueryClient();
  const registry = useQuery({ queryKey: registryKey, queryFn: () => settingsApi.registry() });
  const caps = useQuery({ queryKey: capsKey, queryFn: () => settingsApi.capabilities() });
  const schedules = useQuery({
    queryKey: schedulesKey,
    queryFn: () => settingsApi.schedules(),
    // Job state: poll only while a schedule is pending.
    refetchInterval: (q) => (q.state.data?.some((s) => s.status === "PENDING") ? 30_000 : false),
  });
  const { prompt, modal } = useStepUp();
  const [drafts, setDrafts] = useState<Record<string, unknown>>({});
  const [schedule, setSchedule] = useState<ScheduleValue>({ applyAt: null, error: null });
  const [review, setReview] = useState<DiffEntry[] | null>(null);
  const [historyKey, setHistoryKey] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const focusKey = (useSearch({ strict: false }) as { key?: string }).key;

  useEffect(() => {
    if (focusKey) document.getElementById(`setting-${focusKey}`)?.scrollIntoView({ block: "center" });
  }, [focusKey, registry.data]);

  if (registry.isPending || caps.isPending) return <Loading label={t("c.loading")} />;
  if (registry.isError || caps.isError) {
    return <Failed message={errorMessage(registry.error ?? caps.error)} retryLabel={t("c.retry")} onRetry={() => void registry.refetch()} />;
  }
  const view = registry.data;
  const specs = view.specs.filter((s) => s.group === group);
  const specOf = (key: string): SettingSpec | undefined => view.specs.find((s) => s.key === key);
  const changes: ChangeSet = changedEntries(view.effective, drafts);
  const errors = draftErrors(specs, drafts);
  const themeOk = group !== "store" || themeAllowed(view.effective, drafts);
  const errorCount = Object.keys(errors).length + (themeOk ? 0 : 1);
  const groupKeys = new Set(specs.map((s) => s.key));
  const groupSchedules = (schedules.data ?? []).filter((s) => groupKeys.has(s.key));

  const refresh = () => Promise.all([qc.invalidateQueries({ queryKey: registryKey }), qc.invalidateQueries({ queryKey: schedulesKey })]);

  const onReview = async () => {
    setBusy(true);
    setError(null);
    try {
      setReview(await settingsApi.diff(group, changes));
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const onConfirm = async () => {
    setBusy(true);
    setError(null);
    try {
      if (schedule.applyAt) {
        const applyAt = schedule.applyAt;
        const rows = await withStepUp((token) => settingsApi.schedule(changes, applyAt, { stepUpToken: token }), prompt, api.stepUp);
        setNotice(t("cc.notice.scheduled", { count: rows.length }));
      } else {
        const res = await withStepUp((token) => settingsApi.save(group, changes, { stepUpToken: token }), prompt, api.stepUp);
        setNotice(t("cc.notice.saved", { applied: res.applied.length, queued: res.changeRequests.length }));
      }
      setDrafts({});
      setSchedule({ applyAt: null, error: null });
      setReview(null);
      await refresh();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const onRollback = async (key: string, version: number) => {
    setError(null);
    try {
      await withStepUp((token) => settingsApi.rollback(key, version, { stepUpToken: token }), prompt, api.stepUp);
      setNotice(t("cc.notice.rolledBack", { key, version }));
      setHistoryKey(null);
      await qc.invalidateQueries({ queryKey: registryKey });
    } catch (e) {
      setError(errorMessage(e));
    }
  };

  const onCancelSchedule = async (id: string) => {
    setBusy(true);
    try {
      await settingsApi.cancelSchedule(id);
      await qc.invalidateQueries({ queryKey: schedulesKey });
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const capabilities: Capabilities = caps.data ?? {};
  const canWriteKey = (key: string) => capabilities[key]?.write === true;

  return (
    <>
      <PageTitle>{t(`cc.group.${group}`)}</PageTitle>
      <Muted>{t("cc.screen.hint")}</Muted>
      {group === "store" ? (
        <div className="mt-4">
          <ThemePreview
            primary={String(valueOf(requireSpec(specs, "brand.primary_color"), view.effective, drafts))}
            action={String(valueOf(requireSpec(specs, "brand.action_color"), view.effective, drafts))}
          />
        </div>
      ) : null}
      <div className="mt-4">
        <SchemaForm
          specs={specs}
          effective={view.effective}
          drafts={drafts}
          caps={capabilities}
          errors={errors}
          onChange={(key, value) => setDrafts((d) => ({ ...d, [key]: value }))}
        />
      </div>
      <section className="mt-4 flex flex-wrap gap-2" aria-label={t("cc.screen.history")}>
        {specs.filter((s) => capabilities[s.key]?.read === true).map((s) => (
          <Button key={s.key} variant="ghost" onClick={() => setHistoryKey(s.key)} aria-label={`${t("cc.history.open")} ${s.key}`}>
            {s.key}
          </Button>
        ))}
      </section>
      {notice ? <p role="status" className="mt-3 text-sm">{notice}</p> : null}
      {error ? <p role="alert" className="mt-3 text-sm text-danger">{error}</p> : null}
      {group === "store" && !themeOk ? <p role="alert" className="mt-3 text-sm text-danger">{t("cc.theme.blocked")}</p> : null}
      {hasChanges(changes) || errorCount > 0 ? (
        <SaveBar
          changeCount={Object.keys(changes).length}
          errorCount={errorCount}
          busy={busy}
          schedule={schedule}
          onScheduleChange={setSchedule}
          onReview={() => void onReview()}
          onDiscard={() => {
            setDrafts({});
            setSchedule({ applyAt: null, error: null });
          }}
        />
      ) : null}
      {review ? (
        <DiffPreview
          entries={review}
          specOf={specOf}
          busy={busy}
          scheduledAt={schedule.applyAt}
          onConfirm={() => void onConfirm()}
          onCancel={() => setReview(null)}
        />
      ) : null}
      {historyKey ? (
        <HistoryFor
          settingKey={historyKey}
          canWrite={canWriteKey(historyKey)}
          busy={busy}
          onRollback={(version) => void onRollback(historyKey, version)}
          onClose={() => setHistoryKey(null)}
          currentVersion={view.versions[historyKey]}
        />
      ) : null}
      <div className="mt-6">
        <ScheduleList schedules={groupSchedules as readonly ScheduleEntry[]} busyId={null} onCancel={(id) => void onCancelSchedule(id)} />
      </div>
      {modal}
    </>
  );
}

function HistoryFor(props: {
  settingKey: string;
  canWrite: boolean;
  busy: boolean;
  currentVersion: number | undefined;
  onRollback: (version: number) => void;
  onClose: () => void;
}) {
  const history = useQuery({
    queryKey: ["settings", "history", props.settingKey],
    queryFn: () => settingsApi.history(props.settingKey),
  });
  if (history.isPending) return <Loading label={t("c.loading")} />;
  if (history.isError) return <Failed message={errorMessage(history.error)} retryLabel={t("c.retry")} onRetry={() => void history.refetch()} />;
  return (
    <HistoryDrawer
      settingKey={props.settingKey}
      entries={history.data}
      currentVersion={props.currentVersion}
      canWrite={props.canWrite}
      busy={props.busy}
      onRollback={props.onRollback}
      onClose={props.onClose}
    />
  );
}

function requireSpec(specs: readonly SettingSpec[], key: string): SettingSpec {
  const found = specs.find((s) => s.key === key);
  if (!found) throw new Error(`missing spec ${key}`);
  return found;
}

function themeAllowed(effective: Readonly<Record<string, unknown>>, drafts: Readonly<Record<string, unknown>>): boolean {
  const primary = String(drafts["brand.primary_color"] ?? effective["brand.primary_color"] ?? "");
  const action = String(drafts["brand.action_color"] ?? effective["brand.action_color"] ?? "");
  return canSave(themeBadges(primary, action));
}
