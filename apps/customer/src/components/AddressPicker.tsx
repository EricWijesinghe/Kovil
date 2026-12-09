import { Button, Icon, Loading, Press, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { type Address, listMyAddresses } from "../api/address";
import { preferredAddress } from "../address/addressModel";
import { AddressForm } from "../address/AddressForm";
import { useT } from "../i18n";

/** Checkout address book: pick a saved address (default preselected), or add a new one inline. */
export function AddressPicker({ token, selectedId, onSelect }: {
  token: string;
  selectedId?: string | undefined;
  onSelect: (address: Address) => void;
}) {
  const { t } = useT();
  const [loading, setLoading] = useState(true);
  const [addresses, setAddresses] = useState<Address[]>([]);
  const [message, setMessage] = useState<string | null>(null);
  const [adding, setAdding] = useState(false);

  useEffect(() => {
    listMyAddresses(token)
      .then((list) => {
        setAddresses(list);
        const preferred = preferredAddress(list, selectedId);
        if (preferred && preferred.id !== selectedId) onSelect(preferred);
      })
      .catch(() => setMessage(t("address.loadError")))
      .finally(() => setLoading(false));
    // Runs once per mount; onSelect/selectedId are read for the initial default only.
  }, [token]);

  const added = (saved: Address) => {
    setAdding(false);
    onSelect(saved);
    void listMyAddresses(token).then(setAddresses).catch(() => setMessage(t("address.loadError")));
  };

  return (
    <View style={{ gap: space.sm }} accessibilityLabel={t("address.book")}>
      {loading ? <Loading /> : null}
      {!loading && addresses.length === 0 && !adding ? <Txt dim>{t("address.empty")}</Txt> : null}
      {addresses.map((a) => (
        <Press
          key={a.id}
          onPress={() => onSelect(a)}
          accessibilityRole="radio"
          accessibilityState={{ selected: a.id === selectedId }}
          accessibilityLabel={`${a.recipient}, ${a.roadAddressKo ?? a.roadAddressEn ?? ""} ${a.detail}`}
        >
          <View style={{ flexDirection: "row", alignItems: "center", gap: space.xs, paddingVertical: space.xs }}>
            {a.id === selectedId ? <Icon name="check" size={18} color={color.savings.text} /> : <View style={styles.ring} />}
            <View style={{ flex: 1, gap: 2 }}>
              <View style={{ flexDirection: "row", alignItems: "center", gap: space.xs }}>
                <Txt variant="bodyLg">{a.recipient}</Txt>
                {a.isDefault ? <Txt variant="caption" accessibilityLabel={t("mypage.addresses.default")}>{t("mypage.addresses.default")}</Txt> : null}
              </View>
              <Txt variant="caption" dim>{`${a.roadAddressKo ?? a.roadAddressEn ?? ""} ${a.detail}`}</Txt>
            </View>
          </View>
        </Press>
      ))}
      {!adding ? (
        <Button label={t("address.add")} kind="glass" onPress={() => setAdding(true)} />
      ) : (
        <AddressForm token={token} onSaved={added} onCancel={() => setAdding(false)} />
      )}
      {message ? <Txt tone={color.danger} accessibilityRole="alert">{message}</Txt> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  ring: { width: 18, height: 18, borderRadius: 9, borderWidth: 1.5, borderColor: color.text },
});
