import { Button, Chip, Field, Screen, Txt, color, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { ApiError } from "../../../src/api/client";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { openTicket, type SupportCategory, type SupportSource } from "../../../src/support/supportApi";
import {
  BODY_MAX, CATEGORIES, ORDER_ONLY_CATEGORIES, SUBJECT_MAX, draftErrors, toRequest, type TicketDraft,
} from "../../../src/support/supportModel";

/** Opens a ticket. Order and product screens pass orderId or productId as route params. */
export default function NewTicketScreen() {
  const { t } = useT();
  const { token } = useSession();
  const params = useLocalSearchParams<{ orderId?: string; productId?: string; category?: string }>();
  const source: SupportSource = params.orderId ? "ORDER" : params.productId ? "PRODUCT" : "GENERAL";
  const choices = source === "ORDER" ? [...CATEGORIES, ...ORDER_ONLY_CATEGORIES] : CATEGORIES;
  const [category, setCategory] = useState<SupportCategory>(
    params.category === "SELLER_NO_RESPONSE" ? "SELLER_NO_RESPONSE" : "OTHER",
  );
  const [subject, setSubject] = useState("");
  const [body, setBody] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const draft: TicketDraft = { source, category, subject, body, orderId: params.orderId, productId: params.productId };
  const errors = draftErrors(draft);

  const submit = () => {
    if (!token || errors.length > 0 || busy) return;
    setBusy(true);
    setError(null);
    openTicket(token, toRequest(draft))
      .then((detail) => router.replace({ pathname: "/(shop)/support/[id]", params: { id: detail.ticket.id } }))
      .catch((e: unknown) => setError(e instanceof ApiError && e.status === 404 ? t("support.error.notFound") : t("support.errorGeneric")))
      .finally(() => setBusy(false));
  };

  return (
    <Screen>
      <Txt variant="title">{t("support.newTitle")}</Txt>
      <Txt variant="caption" dim>{t("support.categoryLabel")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.xs }}>
        {choices.map((c) => (
          <Chip key={c} label={t(`support.category.${c}`)} selected={category === c} onPress={() => setCategory(c)} />
        ))}
      </View>
      <Field label={t("support.subjectLabel")} value={subject} onChangeText={setSubject} maxLength={SUBJECT_MAX} accessibilityHint={t("support.subjectHint")} />
      <Field label={t("support.bodyLabel")} value={body} onChangeText={setBody} multiline maxLength={BODY_MAX} />
      {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
      <Button label={t("support.submit")} onPress={submit} disabled={errors.length > 0 || busy} busy={busy} />
    </Screen>
  );
}
