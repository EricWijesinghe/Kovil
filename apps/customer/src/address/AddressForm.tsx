import { Ionicons } from "@expo/vector-icons";
import { Button, Chip, Field, GlassCard, Press, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import {
  type Address, type AddressCandidate, type AddressRequest, createMyAddress, searchAddress, updateMyAddress,
} from "../api/address";
import { ApiError } from "../api/client";
import { useT } from "../i18n";
import { applyCandidate, defaultSearchLang, koreanTwin, type SearchLang } from "./search";
import { draftFrom } from "./addressModel";
import { DIAL_CODES, isForeignPhone, toE164 } from "./phone";
import { firstAddressError, hasLatin, toAddressRequest, type AddressField } from "./validate";

const EMPTY: AddressRequest = { recipient: "", phone: "", countryCode: "KR", postalCode: "", roadAddressKo: "", detail: "" };

/** Add (no `initial`) or edit one delivery address: juso search in EN or KO, manual fields, server rules from address.yaml. */
export function AddressForm({ token, initial, onSaved, onCancel }: {
  token: string;
  initial?: Address | undefined;
  onSaved: (saved: Address) => void;
  onCancel: () => void;
}) {
  const { t, locale } = useT();
  const [draft, setDraft] = useState<AddressRequest>(() => (initial ? draftFrom(initial) : EMPTY));
  const [lang, setLang] = useState<SearchLang>(() => defaultSearchLang(locale));
  const [query, setQuery] = useState("");
  const [candidates, setCandidates] = useState<AddressCandidate[]>([]);
  const [message, setMessage] = useState<string | null>(null);
  const [field, setField] = useState<AddressField | null>(null);
  const [saving, setSaving] = useState(false);
  const [dial, setDial] = useState("+82");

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
    const full = { ...draft, phone: toE164(dial, draft.phone) };
    const bad = firstAddressError(full);
    setField(bad);
    if (bad || saving) return;
    setSaving(true);
    setMessage(null);
    try {
      const body = toAddressRequest(full);
      onSaved(initial ? await updateMyAddress(token, initial.id, body) : await createMyAddress(token, body));
    } catch (e) {
      setMessage(e instanceof ApiError && e.status === 409 ? t("address.limit") : t("address.saveError"));
    } finally {
      setSaving(false);
    }
  };

  const err = (f: AddressField) => {
    if (field !== f) return undefined;
    if (f === "detail" && hasLatin(draft.detail)) return t("address.detailNumbersOnly");
    return t(f === "phone" ? "address.phoneKrMobile" : "address.required");
  };
  const foreign = isForeignPhone(toE164(dial, draft.phone));

  return (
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
      {draft.roadAddressEn && !draft.roadAddressKo ? <Txt variant="caption" dim>{t("address.koRoadHint")}</Txt> : null}
      <Field label={t("address.detail")} value={draft.detail} keyboardType="numbers-and-punctuation" error={err("detail")}
        onChangeText={(v) => setDraft({ ...draft, detail: v })} />
      <Press onPress={() => setDraft({ ...draft, isDefault: !draft.isDefault })} accessibilityRole="checkbox" accessibilityState={{ checked: !!draft.isDefault }}>
        <View style={{ flexDirection: "row", alignItems: "center", gap: space.xs }}>
          <Ionicons name={draft.isDefault ? "checkbox" : "square-outline"} size={20} color={draft.isDefault ? color.savings.text : color.textFaint} />
          <Txt variant="body">{t("address.setDefault")}</Txt>
        </View>
      </Press>
      {message ? <Txt tone={color.danger} accessibilityRole="alert">{message}</Txt> : null}
      <Button label={t("address.save")} disabled={saving} onPress={() => void save()} />
      <Button label={t("mypage.addresses.cancel")} kind="glass" onPress={onCancel} />
    </GlassCard>
  );
}
