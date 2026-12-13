import { color, space, Txt } from "@kovil/ui";
import type { UseQueryResult } from "@tanstack/react-query";
import type { ReactNode } from "react";
import { ActivityIndicator, View } from "react-native";
import { errorKey } from "../api/errors";
import { useT } from "../i18n";
import { AButton } from "./Kit";

export function Loading() {
  const { t } = useT();
  return (
    <View style={{ padding: space.xxl, alignItems: "center" }} accessibilityLabel={t("c.loading")}>
      <ActivityIndicator color={color.text} size="large" />
    </View>
  );
}

export function ErrorBox({ error, onRetry }: { error: unknown; onRetry?: () => void }) {
  const { t } = useT();
  return (
    <View style={{ padding: space.xl, alignItems: "center", gap: space.md }} accessibilityRole="alert">
      <Txt dim style={{ textAlign: "center" }}>
        {t(errorKey(error))}
      </Txt>
      {onRetry ? <AButton kind="o" small label={t("c.retry")} onPress={onRetry} /> : null}
    </View>
  );
}

export function Empty({ text }: { text?: string }) {
  const { t } = useT();
  return (
    <View style={{ padding: space.xxl, alignItems: "center" }}>
      <Txt dim style={{ textAlign: "center" }}>
        {text ?? t("c.empty")}
      </Txt>
    </View>
  );
}

/** Loading, error-with-retry or the content for one query. */
export function QueryView<T>({ q, children }: { q: UseQueryResult<T>; children: (data: T) => ReactNode }) {
  if (q.isPending) return <Loading />;
  if (q.isError) return <ErrorBox error={q.error} onRetry={() => void q.refetch()} />;
  return <>{children(q.data)}</>;
}
