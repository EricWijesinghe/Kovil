import { Button, Failed, GlassCard, Loading, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { View } from "react-native";
import { deleteMyAddress, listMyAddresses, updateMyAddress, type Address } from "../../../src/api/address";
import { AddressForm } from "../../../src/address/AddressForm";
import { defaultRequest, withDefault } from "../../../src/address/addressModel";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type LoadState = { status: "loading" } | { status: "error" } | { status: "ready"; items: Address[] };

/** Saved delivery addresses: set default, edit, add, delete (with confirm). Action failures keep the list. */
export default function AddressesScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<LoadState>({ status: "loading" });
  const [editing, setEditing] = useState<Address | "new" | null>(null);
  const [confirmId, setConfirmId] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  const load = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    listMyAddresses(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  }, [token]);
  useEffect(load, [load]);

  const items = state.status === "ready" ? state.items : [];
  const keep = (next: Address[]) => setState({ status: "ready", items: next });

  const setDefault = (a: Address) => {
    if (!token || busyId) return;
    setBusyId(a.id);
    setMessage(null);
    updateMyAddress(token, a.id, defaultRequest(a))
      .then(() => keep(withDefault(items, a.id)))
      .catch(() => setMessage(t("mypage.addresses.setDefaultError")))
      .finally(() => setBusyId(null));
  };

  const remove = (id: string) => {
    if (!token || busyId) return;
    setBusyId(id);
    setMessage(null);
    deleteMyAddress(token, id)
      .then(() => {
        setConfirmId(null);
        keep(items.filter((a) => a.id !== id));
      })
      .catch(() => setMessage(t("mypage.addresses.deleteError")))
      .finally(() => setBusyId(null));
  };

  const saved = () => {
    setEditing(null);
    load();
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
      {state.status === "ready" && editing && token ? (
        <AddressForm token={token} initial={editing === "new" ? undefined : editing} onSaved={saved} onCancel={() => setEditing(null)} />
      ) : null}
      {state.status === "ready" && !editing && items.length === 0 ? <Txt dim>{t("mypage.addresses.empty")}</Txt> : null}
      {state.status === "ready" && !editing
        ? items.map((a) => (
            <GlassCard key={a.id}>
              <View style={{ flexDirection: "row", alignItems: "center", gap: space.xs }}>
                <Txt variant="bodyLg">{a.recipient}</Txt>
                {a.isDefault ? <Txt variant="caption">{t("mypage.addresses.default")}</Txt> : null}
              </View>
              <Txt variant="caption" dim>{`${a.roadAddressKo ?? a.roadAddressEn ?? ""} ${a.detail}`}</Txt>
              <Txt variant="caption" dim>{a.phone}</Txt>
              {confirmId === a.id ? (
                <View style={{ gap: space.xs }}>
                  <Txt variant="caption">{t("mypage.addresses.deleteConfirm")}</Txt>
                  <Button label={t("mypage.addresses.confirmDelete")} disabled={busyId !== null} onPress={() => remove(a.id)} />
                  <Button label={t("mypage.addresses.cancel")} kind="glass" onPress={() => setConfirmId(null)} />
                </View>
              ) : (
                <View style={{ gap: space.xs }}>
                  {a.isDefault ? null : (
                    <Button label={t("mypage.addresses.setDefault")} kind="glass" disabled={busyId !== null} onPress={() => setDefault(a)} />
                  )}
                  <Button label={t("mypage.addresses.edit")} kind="glass" disabled={busyId !== null} onPress={() => setEditing(a)} />
                  <Button label={t("mypage.addresses.delete")} kind="glass" disabled={busyId !== null} onPress={() => setConfirmId(a.id)} />
                </View>
              )}
            </GlassCard>
          ))
        : null}
      {state.status === "ready" && !editing ? (
        <Button label={t("mypage.addresses.add")} onPress={() => setEditing("new")} />
      ) : null}
      {message ? <Txt tone={color.danger} accessibilityRole="alert">{message}</Txt> : null}
    </Screen>
  );
}
