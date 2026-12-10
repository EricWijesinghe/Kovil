import { Button, Chip, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { addQuickReply, deleteQuickReply, listQuickReplies, type QuickReplyView } from "../api/sellerChat";
import { DEMO, USE_MOCK } from "../api/config";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { validateQuickReply } from "./chat";
import { useSellerAction } from "./useSellerAction";

/** Saved seller replies (S-26): tap one to fill the composer, save the current draft, or remove one. */
export function QuickReplies({ draft, onPick }: { draft: string; onPick: (body: string) => void }) {
  const { t } = useT();
  const { token } = useSession();
  const [items, setItems] = useState<QuickReplyView[]>([]);
  const [error, setError] = useState<string | null>(null);
  const { busy, failed, run } = useSellerAction(() => undefined);

  useEffect(() => {
    if (!token || (USE_MOCK && !DEMO)) return;
    listQuickReplies(token)
      .then(setItems)
      .catch(() => setError("sellerOps.errors.actionFailed"));
  }, [token]);

  const save = () => {
    const problem = validateQuickReply(draft, items.length);
    setError(problem);
    if (problem || !token) return;
    void run(async () => {
      const saved = await addQuickReply(token, draft.trim());
      setItems((s) => [...s, saved]);
    });
  };

  const remove = (id: string) => {
    if (!token) return;
    void run(async () => {
      await deleteQuickReply(token, id);
      setItems((s) => s.filter((r) => r.id !== id));
    });
  };

  return (
    <View style={{ gap: space.sm }}>
      <Txt variant="caption">{t("sellerChat.quickReplies.title")}</Txt>
      {items.length === 0 ? <Txt variant="caption">{t("sellerChat.quickReplies.empty")}</Txt> : null}
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 8 }}>
        {items.map((r) => (
          <View key={r.id} style={{ flexDirection: "row", gap: 4 }}>
            <Chip label={r.body} onPress={() => onPick(r.body)} />
            <Chip label={t("sellerChat.quickReplies.remove")} onPress={() => remove(r.id)} />
          </View>
        ))}
      </View>
      <Button label={t("sellerChat.quickReplies.save")} kind="glass" busy={busy} onPress={save} />
      {error ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t(error)}</Txt> : null}
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
    </View>
  );
}
