import { Button, Failed, GlassCard, Loading, Press, Screen, Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { deleteMyAddress, listMyAddresses, type Address } from "../../../src/api/address";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type LoadState = { status: "loading" } | { status: "error" } | { status: "ready"; items: Address[] };

/** Saved delivery addresses. Add/edit stays in checkout; this screen lists and removes. */
export default function AddressesScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<LoadState>({ status: "loading" });

  const load = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    listMyAddresses(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  }, [token]);
  useEffect(load, [load]);

  const remove = (id: string) => {
    if (!token) return;
    deleteMyAddress(token, id).then(load).catch(() => setState({ status: "error" }));
  };

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("mypage.addresses.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? (
        <Failed text={t("mypage.addresses.error")} retryLabel={t("c.retry")} onRetry={load} />
      ) : null}
      {state.status === "ready" && state.items.length === 0 ? <Txt dim>{t("mypage.addresses.empty")}</Txt> : null}
      {state.status === "ready"
        ? state.items.map((a) => (
            <GlassCard key={a.id}>
              <Txt variant="bodyLg">{a.recipient}</Txt>
              <Txt variant="caption" dim>{a.roadAddressEn ?? a.detail}</Txt>
              {a.isDefault ? <Txt variant="caption">{t("mypage.addresses.default")}</Txt> : null}
              <Button label={t("mypage.addresses.delete")} kind="glass" onPress={() => remove(a.id)} />
            </GlassCard>
          ))
        : null}
    </Screen>
  );
}
