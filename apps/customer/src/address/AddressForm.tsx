import { Button, Field, GlassCard, Press, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import {
  type Address, type AddressCandidate, type AddressRequest, createMyAddress, searchAddress, updateMyAddress,
} from "../api/address";
import { ApiError } from "../api/client";
import { useT } from "../i18n";
import { draftFrom } from "./addressModel";
import { firstAddressError, toAddressRequest, type AddressField } from "./validate";

const EMPTY: AddressRequest = { recipient: "", phone: "", countryCode: "KR", postalCode: "", roadAddressKo: "", detail: "" };

/** Add (no `initial`) or edit one delivery address: juso search, manual fields, server rules from address.yaml. */
export function AddressForm({ token, initial, onSaved, onCancel }: {
  token: string;
  initial?: Address | undefined;
  onSaved: (saved: Address) => void;
  onCancel: () => void;
}) {
  const { t } = useT();
  const [draft, setDraft] = useState<AddressRequest>(() => (initial ? draftFrom(initial) : EMPTY));
  const [query, setQuery] = useState("");
  const [candidates, setCandidates] = useState<AddressCandidate[]>([]);
  const [message, setMessage] = useState<string | null>(null);
  const [field, setField] = useState<AddressField | null>(null);
  const [saving, setSaving] = useState(false);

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
    const bad = firstAddressError(draft);
    setField(bad);
    if (bad || saving) return;
    setSaving(true);
    setMessage(null);
    try {
      const body = toAddressRequest(draft);
      onSaved(initial ? await updateMyAddress(token, initial.id, body) : await createMyAddress(token, body));
    } catch (e) {
      setMessage(e instanceof ApiError && e.status === 409 ? t("address.limit") : t("address.saveError"));
    } finally {
      setSaving(false);
    }
  };

  const err = (f: AddressField) => (field === f ? t(f === "phone" ? "address.phoneKrMobile" : "address.required") : undefined);

  return (
    <GlassCard>
      <Field label={t("address.query")} value={query} onChangeText={setQuery} onSubmitEditing={() => void search()} />
      <Button label={t("address.search")} kind="glass" onPress={() => void search()} />
      <View style={{ gap: space.xs }}>
        {candidates.map((c, i) => (
          <Press key={`${c.zipCode ?? ""}-${i}`} onPress={() => pick(c)} accessibilityRole="button" accessibilityLabel={c.roadAddress}>
            <Txt variant="caption" style={{ padding: space.xs }}>{c.roadAddress}</Txt>
          </Press>
        ))}
      </View>
      <Field label={t("address.recipient")} value={draft.recipient} error={err("recipient")}
        onChangeText={(v) => setDraft({ ...draft, recipient: v })} />
      <Field label={t("address.phone")} value={draft.phone} keyboardType="phone-pad" error={err("phone")}
        onChangeText={(v) => setDraft({ ...draft, phone: v })} />
      <Field label={t("address.postalCode")} value={draft.postalCode} keyboardType="number-pad" error={err("postalCode")}
        onChangeText={(v) => setDraft({ ...draft, postalCode: v })} />
      <Field label={t("address.road")} value={draft.roadAddressKo ?? ""} error={err("roadAddressKo")}
        onChangeText={(v) => setDraft({ ...draft, roadAddressKo: v })} />
      <Field label={t("address.detail")} value={draft.detail} error={err("detail")}
        onChangeText={(v) => setDraft({ ...draft, detail: v })} />
      {message ? <Txt tone={color.danger} accessibilityRole="alert">{message}</Txt> : null}
      <Button label={t("address.save")} disabled={saving} onPress={() => void save()} />
      <Button label={t("mypage.addresses.cancel")} kind="glass" onPress={onCancel} />
    </GlassCard>
  );
}
