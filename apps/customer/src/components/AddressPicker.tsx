import { Button, Field, GlassCard, Icon, Press, Txt, color, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { type Address, type AddressCandidate, type AddressRequest, createMyAddress, listMyAddresses, searchAddress } from "../api/address";
import { ApiError } from "../api/client";
import { firstAddressError, toAddressRequest, type AddressField } from "../address/validate";
import { applyCandidate, defaultSearchLang, koreanTwin, type SearchLang } from "../address/search";
import { useT } from "../i18n";

const EMPTY: AddressRequest = { recipient: "", phone: "", countryCode: "KR", postalCode: "", roadAddressKo: "", detail: "" };

/** Address book for checkout: pick a saved address, or search juso and save a new one. */
export function AddressPicker({ token, selectedId, onSelect }: {
  token: string;
  selectedId?: string | undefined;
  onSelect: (address: Address) => void;
}) {
  const { t, locale } = useT();
  const [addresses, setAddresses] = useState<Address[]>([]);
  const [draft, setDraft] = useState<AddressRequest>(EMPTY);
  const [query, setQuery] = useState("");
  const [candidates, setCandidates] = useState<AddressCandidate[]>([]);
  const [message, setMessage] = useState<string | null>(null);
  const [field, setField] = useState<AddressField | null>(null);
  const [adding, setAdding] = useState(false);
  const [lang, setLang] = useState<SearchLang>(() => defaultSearchLang(locale));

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
      const found = await searchAddress(token, query.trim(), lang);
      setCandidates(found);
      if (found.length === 0) setMessage(t("address.noResults"));
    } catch (e) {
      const unavailable = e instanceof ApiError && e.code === "ADDRESS_SEARCH_UNAVAILABLE";
      setMessage(unavailable ? t("address.searchUnavailable") : t("address.loadError"));
    }
  };

  // An English pick is saved as a Korean address: its Korean twin comes from a Korean search by postal code.
  const koreanOf = async (c: AddressCandidate) => {
    if (!c.zipCode) return undefined;
    try {
      return koreanTwin(c, await searchAddress(token, c.zipCode, "KO"));
    } catch {
      return undefined; // the Korean road is then typed or searched by hand (koRoadHint)
    }
  };

  const pick = async (c: AddressCandidate) => {
    const twin = lang === "EN" ? await koreanOf(c) : undefined;
    setDraft((d) => applyCandidate(d, lang, c, twin));
    setCandidates([]);
  };

  const save = async () => {
    const bad = firstAddressError(draft);
    setField(bad);
    if (bad) return;
    try {
      const saved = await createMyAddress(token, toAddressRequest(draft));
      setAddresses([...addresses, saved]);
      setDraft(EMPTY);
      setAdding(false);
      onSelect(saved);
    } catch (e) {
      setMessage(e instanceof ApiError && e.status === 409 ? t("address.limit") : t("address.saveError"));
    }
  };

  const err = (f: AddressField) => (field === f ? t(f === "phone" ? "address.phoneKrMobile" : "address.required") : undefined);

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
            {a.isDefault ? <Txt variant="caption" tone={color.savings.text}>{t("mypage.addresses.default")}</Txt> : null}
          </GlassCard>
        </Press>
      ))}
      {!adding ? (
        <Button label={t("address.add")} kind="glass" onPress={() => setAdding(true)} />
      ) : (
        <GlassCard>
          <View style={{ flexDirection: "row", gap: space.xs }}>
            {(["EN", "KO"] as const).map((l) => (
              <Press key={l} onPress={() => setLang(l)} accessibilityRole="radio" accessibilityState={{ selected: lang === l }}>
                <Txt variant="caption" tone={lang === l ? color.savings.text : color.textDim}>{t(l === "EN" ? "address.langEn" : "address.langKo")}</Txt>
              </Press>
            ))}
          </View>
          <Field label={t("address.query")} value={query} onChangeText={setQuery} onSubmitEditing={() => void search()} />
          <Txt variant="caption" dim>{t("address.searchHint")}</Txt>
          <Button label={t("address.search")} kind="glass" onPress={() => void search()} />
          {candidates.map((c, i) => (
            <Press key={`${c.zipCode ?? ""}-${i}`} onPress={() => void pick(c)} accessibilityRole="button" accessibilityLabel={c.roadAddress}>
              <View style={{ padding: space.xs, gap: 2 }}>
                <Txt variant="body">{c.roadAddress}</Txt>
                <Txt variant="caption" dim>{`${c.zipCode ?? ""}${c.jibunAddress ? ` · ${c.jibunAddress}` : ""}`}</Txt>
              </View>
            </Press>
          ))}
          <Field label={t("address.recipient")} value={draft.recipient} error={err("recipient")}
            onChangeText={(v) => setDraft({ ...draft, recipient: v })} />
          <Field label={t("address.phone")} value={draft.phone} keyboardType="phone-pad" error={err("phone")}
            onChangeText={(v) => setDraft({ ...draft, phone: v })} />
          <Field label={t("address.postalCode")} value={draft.postalCode} keyboardType="number-pad" error={err("postalCode")}
            onChangeText={(v) => setDraft({ ...draft, postalCode: v })} />
          <Field label={t("address.road")} value={draft.roadAddressKo ?? ""} error={err("roadAddressKo")}
            onChangeText={(v) => setDraft({ ...draft, roadAddressKo: v })} />
          {draft.roadAddressEn && !draft.roadAddressKo ? <Txt variant="caption" dim>{t("address.koRoadHint")}</Txt> : null}
          <Field label={t("address.detail")} value={draft.detail} error={err("detail")}
            onChangeText={(v) => setDraft({ ...draft, detail: v })} />
          <Press onPress={() => setDraft({ ...draft, isDefault: !draft.isDefault })} accessibilityRole="checkbox" accessibilityState={{ checked: !!draft.isDefault }}>
            <View style={{ flexDirection: "row", alignItems: "center", gap: space.xs }}>
              <Ionicons name={draft.isDefault ? "checkbox" : "square-outline"} size={20} color={draft.isDefault ? color.savings.text : color.textFaint} />
              <Txt variant="body">{t("address.setDefault")}</Txt>
            </View>
          </Press>
          <Button label={t("address.save")} onPress={() => void save()} />
        </GlassCard>
      )}
      {message ? <Txt tone={color.danger} accessibilityRole="alert">{message}</Txt> : null}
    </View>
  );
}
