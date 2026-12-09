import { Button, Field, Icon, Press, Txt, color, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { MAX_CHAT_PHOTOS } from "./buyerChat";

/** Composer: attach (C-33), text field, send. Photo count shows on the attach button. */
export function ChatComposer({ draft, photoCount, error, busy, canAttach, onChange, onAttach, onSend }: {
  draft: string; photoCount: number; error: string | null; busy: boolean; canAttach: boolean;
  onChange: (v: string) => void; onAttach: () => void; onSend: () => void;
}) {
  const { t } = useT();
  return (
    <View style={styles.wrap}>
      <View style={styles.row}>
        <Press onPress={onAttach} disabled={!canAttach} accessibilityRole="button"
          accessibilityLabel={canAttach ? t("buyerChat.attach") : t("buyerChat.attachUnavailable")} style={styles.attach}>
          <Icon name="plus" size={20} color={canAttach ? color.text : color.textFaint} />
          {photoCount > 0 ? <Txt variant="caption">{`${photoCount}/${MAX_CHAT_PHOTOS}`}</Txt> : null}
        </Press>
        <View style={styles.field}>
          <Field label={t("chat.room.composeLabel")} value={draft} multiline maxLength={2000}
            placeholder={t("chat.room.composePlaceholder")} error={error ? t(error) : undefined} onChangeText={onChange} />
        </View>
      </View>
      <Button label={t("chat.room.send")} busy={busy} onPress={onSend} />
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  row: { flexDirection: "row", alignItems: "flex-end", gap: space.sm },
  attach: { alignItems: "center", padding: space.sm },
  field: { flex: 1 },
});
