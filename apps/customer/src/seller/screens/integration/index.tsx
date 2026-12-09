import { Button, Failed, Field, GlassCard, GlassSheet, ListSkeleton, Screen, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { Pressable, StyleSheet, View } from "react-native";
import {
  disconnectIntegration,
  getIntegration,
  issueApiKey,
  listSyncErrors,
  type IntegrationView,
  type IssuedApiKey,
  type SyncError,
} from "../../../api/solutionIntegration";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useAsyncData } from "../../money/useAsyncData";
import { isConnected, runDisconnect, runIssueKey, SOLUTION_NAME_MAX } from "../../integration/logic";

/** Seller center > Integration: ERP connection status, API key (shown once), sync counters and errors. */
export default function IntegrationScreen() {
  const { t } = useT();
  const { token } = useSession();
  const integration = useAsyncData(getIntegration, token);
  const errors = useAsyncData(listSyncErrors, token);
  const [name, setName] = useState("");
  const [issued, setIssued] = useState<IssuedApiKey | null>(null);
  const [copied, setCopied] = useState(false);
  const [errorKey, setErrorKey] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const view = integration.state.status === "ready" ? integration.state.data : null;

  const reloadAll = () => {
    integration.reload();
    errors.reload();
  };

  const api = {
    issueApiKey: (solutionName: string) => issueApiKey(token ?? "", solutionName),
    disconnect: () => disconnectIntegration(token ?? ""),
  };

  const issue = async () => {
    if (!token) return;
    setBusy(true);
    const result = await runIssueKey(api, view?.solutionName ?? name);
    setBusy(false);
    if (result.ok) {
      setIssued(result.value);
      setCopied(false);
      setName("");
      setErrorKey(null);
      reloadAll();
    } else setErrorKey(result.errorKey);
  };

  const disconnect = async () => {
    if (!token) return;
    const result = await runDisconnect(api);
    if (result.ok) reloadAll();
    else setErrorKey(result.errorKey);
  };

  const copyKey = async () => {
    const clipboard = globalThis.navigator?.clipboard;
    if (!issued) return;
    if (!clipboard) {
      setErrorKey("sellerIntegration.errors.copyFailed");
      return;
    }
    try {
      await clipboard.writeText(issued.apiKey);
      setCopied(true);
    } catch {
      setErrorKey("sellerIntegration.errors.copyFailed");
    }
  };

  return (
    <Screen>
      <Txt variant="title">{t("sellerIntegration.title")}</Txt>
      {integration.state.status === "loading" ? <ListSkeleton rows={2} /> : null}
      {integration.state.status === "error" ? (
        <Failed text={t("sellerIntegration.loadFailed")} retryLabel={t("sellerIntegration.retry")} onRetry={reloadAll} />
      ) : null}
      {view ? (
        <StatusCard view={view} name={name} onName={setName} busy={busy} onIssue={issue} onDisconnect={disconnect} />
      ) : null}
      {errorKey ? <Txt variant="caption" tone={color.danger}>{t(errorKey)}</Txt> : null}
      {view ? <Metrics view={view} /> : null}
      <ErrorList state={errors.state} onRetry={errors.reload} />

      <GlassSheet visible={issued !== null} onClose={() => setIssued(null)}>
        <Txt variant="title">{t("sellerIntegration.key.title")}</Txt>
        <Txt variant="caption" dim>{t("sellerIntegration.key.once")}</Txt>
        <Txt selectable variant="bodyLg">{issued?.apiKey ?? ""}</Txt>
        <Button label={copied ? t("sellerIntegration.key.copied") : t("sellerIntegration.key.copy")} onPress={copyKey} />
        <Button label={t("sellerIntegration.key.done")} kind="glass" onPress={() => setIssued(null)} />
      </GlassSheet>
    </Screen>
  );
}

function StatusCard({
  view,
  name,
  onName,
  busy,
  onIssue,
  onDisconnect,
}: {
  view: IntegrationView;
  name: string;
  onName: (value: string) => void;
  busy: boolean;
  onIssue: () => void;
  onDisconnect: () => void;
}) {
  const { t } = useT();
  const connected = isConnected(view.status);
  const needsName = view.solutionName === null;
  return (
    <GlassCard strong>
      <View style={styles.headRow}>
        <View style={[styles.dot, { backgroundColor: connected ? color.success : color.textFaint }]} />
        <Txt variant="bodyLg">{view.solutionName ?? t("sellerIntegration.noSolution")}</Txt>
      </View>
      <Txt variant="caption" dim>{t(`sellerIntegration.status.${view.status}`)}</Txt>
      <Txt variant="caption" dim>
        {t("sellerIntegration.lastSync", { time: view.lastSyncAt ? new Date(view.lastSyncAt).toLocaleString() : t("sellerIntegration.neverSynced") })}
      </Txt>
      {view.apiKeyPrefix ? <Txt variant="caption" dim>{t("sellerIntegration.keyPrefix", { prefix: view.apiKeyPrefix })}</Txt> : null}
      {needsName ? (
        <Field label={t("sellerIntegration.solutionName")} value={name} maxLength={SOLUTION_NAME_MAX} onChangeText={onName} />
      ) : null}
      <Button label={t(connected ? "sellerIntegration.rotateKey" : "sellerIntegration.issueKey")} onPress={onIssue} busy={busy} />
      {connected ? (
        <Pressable onPress={onDisconnect} accessibilityRole="button" style={styles.disconnect}>
          <Txt variant="caption" tone={color.danger} style={styles.disconnectText}>{t("sellerIntegration.disconnect")}</Txt>
        </Pressable>
      ) : null}
    </GlassCard>
  );
}

function Metrics({ view }: { view: IntegrationView }) {
  const { t } = useT();
  const items = [
    { key: "products", value: view.metrics.products },
    { key: "stock", value: view.metrics.stock },
    { key: "tracking", value: view.metrics.tracking },
  ] as const;
  return (
    <View style={styles.row}>
      {items.map((item) => (
        <GlassCard key={item.key}>
          <Txt variant="title">{item.value}</Txt>
          <Txt variant="caption" dim>{t(`sellerIntegration.metrics.${item.key}`)}</Txt>
        </GlassCard>
      ))}
    </View>
  );
}

function ErrorList({ state, onRetry }: { state: { status: string; data?: SyncError[] }; onRetry: () => void }) {
  const { t } = useT();
  if (state.status === "loading") return <ListSkeleton rows={2} />;
  if (state.status === "error") {
    return <Failed text={t("sellerIntegration.loadFailed")} retryLabel={t("sellerIntegration.retry")} onRetry={onRetry} />;
  }
  const rows = state.data ?? [];
  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("sellerIntegration.errors.title")}</Txt>
      {rows.length === 0 ? <Txt variant="caption" dim>{t("sellerIntegration.errors.empty")}</Txt> : null}
      {rows.map((row) => (
        <View key={`${row.occurredAt}-${row.scope}-${row.message}`} style={styles.errorRow}>
          <Txt variant="caption" dim>{new Date(row.occurredAt).toLocaleString()}</Txt>
          <Txt variant="caption">{t(`sellerIntegration.scope.${row.scope}`)}</Txt>
          <Txt variant="caption">{row.message}</Txt>
        </View>
      ))}
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  headRow: { flexDirection: "row", alignItems: "center", gap: space.sm },
  dot: { width: space.sm, height: space.sm, borderRadius: space.sm / 2 },
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
  disconnect: { alignSelf: "flex-end", paddingVertical: space.xs },
  disconnectText: { fontWeight: "600" },
  errorRow: { gap: space.xs, paddingVertical: space.sm },
});
