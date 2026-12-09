import { Button, Chip, Field, GlassCard, Icon, Press, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { type Address, type AddressCandidate, type AddressRequest, createMyAddress, listMyAddresses, searchAddress } from "../api/address";
import { ApiError } from "../api/client";
import { firstAddressError, hasLatin, toAddressRequest, type AddressField } from "../address/validate";
import { DIAL_CODES, isForeignPhone, toE164 } from "../address/phone";
import { useT } from "../i18n";

const EMPTY: AddressRequest = { recipient: "", phone: "", countryCode: "KR", postalCode: "", roadAddressKo: "", detail: "" };

/** Address book for checkout: pick a saved address, or search juso and save a new one. */
export function AddressPicker({ token, selectedId, onSelect }: {
  token: string;
  selectedId?: string | undefined;
  onSelect: (address: Address) => void;
}) {
  const { t } = useT();
  const [addresses, setAddresses] = useState<Address[]>([]);
  const [draft, setDraft] = useState<AddressRequest>(EMPTY);
  const [query, setQuery] = useState("");
  const [candidates, setCandidates] = useState<AddressCandidate[]>([]);
  const [message, setMessage] = useState<string | null>(null);
  const [field, setField] = useState<AddressField | null>(null);
  const [adding, setAdding] = useState(false);
  const [dial, setDial] = useState<string>("+82");

  useEffect(() => {
    listMyAddresses(token)
      .then((list) => {
        setAddresses(list);
        const preferred = list.find((a) => a.id === selectedId) ?? list.find((a) => a.isDefault) ?? list[0];
        if (preferred && preferred.id !== selectedId) onSelect(preferred);
      })
      .catch(() => setMessage(t("address.loadError")));
    // Runs once per mount; onSelect/selectedId are read for the initial default only.
  }, [token]);

  const search = async () => {
    if (query.trim().length < 2) return;
    setMessage(null);
    try {
      setCandidates(await searchAddress(token, query.trim()));
    } catch (e) {
      const unavailable = e instanceof ApiError && e.code === "ADDRESS_SEARCH_UNAVAILABLE";
      setMessage(unavailable ? t("address.searchUnavailable") : t("address.loadError"));
    }
  };

  const pick = (c: AddressCandidate) => {
    setDraft({ ...draft, roadAddressKo: c.roadAddress ?? "", postalCode: c.zipCode ?? "" });
    setCandidates([]);
  };

  const save = async () => {
    const full = { ...draft, phone: toE164(dial, draft.phone) };
    const bad = firstAddressError(full);
    setField(bad);
    if (bad) return;
    try {
      const saved = await createMyAddress(token, toAddressRequest(full));
      setAddresses([...addresses, saved]);
      setDraft(EMPTY);
      setAdding(false);
      onSelect(saved);
    } catch (e) {
      setMessage(e instanceof ApiError && e.status === 409 ? t("address.limit") : t("address.saveError"));
    }
  };

  const err = (f: AddressField) => {
    if (field !== f) return undefined;
    if (f === "detail" && hasLatin(draft.detail)) return t("address.detailNumbersOnly");
    return t(f === "phone" ? "address.phoneKrMobile" : "address.required");
  };
  const foreign = isForeignPhone(toE164(dial, draft.phone));

  return (
    <View style={{ gap: space.sm }} accessibilityLabel={t("address.book")}>
      {addresses.map((a) => (
        <Press
          key={a.id}
          onPress={() => onSelect(a)}
          accessibilityRole="radio"
          accessibilityState={{ selected: a.id === selectedId }}
          accessibilityLabel={`${a.recipient}, ${a.roadAddressKo ?? a.roadAddressEn ?? ""} ${a.detail}`}
        >
          <GlassCard>
            <View style={{ flexDirection: "row", alignItems: "center", gap: space.xs }}>
              <Txt variant="bodyLg">{a.recipient}</Txt>
              {a.id === selectedId ? <Icon name="check" size={16} color={color.savings.text} /> : null}
            </View>
            <Txt variant="caption" dim>{`${a.roadAddressKo ?? a.roadAddressEn ?? ""} ${a.detail}`}</Txt>
          </GlassCard>
        </Press>
      ))}
      {!adding ? (
        <Button label={t("address.add")} kind="glass" onPress={() => setAdding(true)} />
      ) : (
        <GlassCard>
          <Field label={t("address.query")} value={query} onChangeText={setQuery} onSubmitEditing={() => void search()} />
          <Button label={t("address.search")} kind="glass" onPress={() => void search()} />
          {candidates.map((c, i) => (
            <Press key={`${c.zipCode ?? ""}-${i}`} onPress={() => pick(c)} accessibilityRole="button" accessibilityLabel={c.roadAddress}>
              <Txt variant="caption" style={{ padding: space.xs }}>{c.roadAddress}</Txt>
            </Press>
          ))}
          <Field label={t("address.recipient")} value={draft.recipient} error={err("recipient")}
            onChangeText={(v) => setDraft({ ...draft, recipient: v })} />
          <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.xs }} accessibilityLabel={t("address.countryCode")}>
            {DIAL_CODES.map((code) => (
              <Chip key={code} label={code} selected={dial === code} onPress={() => setDial(code)} />
            ))}
          </View>
          <Field label={t("address.phone")} value={draft.phone} keyboardType="phone-pad" error={err("phone")}
            onChangeText={(v) => setDraft({ ...draft, phone: v })} />
          {foreign ? <Txt variant="caption" tone={color.danger}>{t("address.phoneForeign")}</Txt> : null}
          <Field label={t("address.postalCode")} value={draft.postalCode} keyboardType="number-pad" error={err("postalCode")}
            onChangeText={(v) => setDraft({ ...draft, postalCode: v })} />
          <Field label={t("address.road")} value={draft.roadAddressKo ?? ""} error={err("roadAddressKo")}
            onChangeText={(v) => setDraft({ ...draft, roadAddressKo: v })} />
          <Field label={t("address.detail")} value={draft.detail} keyboardType="numbers-and-punctuation" error={err("detail")}
            onChangeText={(v) => setDraft({ ...draft, detail: v })} />
          <Button label={t("address.save")} onPress={() => void save()} />
        </GlassCard>
      )}
      {message ? <Txt tone={color.danger} accessibilityRole="alert">{message}</Txt> : null}
    </View>
  );
}
