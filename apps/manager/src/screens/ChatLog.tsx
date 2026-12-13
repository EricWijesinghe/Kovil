import { color, radius, space, Txt } from "@kovil/ui";
import { useState } from "react";
import { Pressable, View } from "react-native";
import type { ChatMessage } from "../api/cs";
import { useT } from "../i18n";
import { kstStamp } from "../rules/time";
import { Empty } from "../ui/States";

/**
 * Read view of a thread: each message in the reader's language with the original behind a toggle (A-16).
 * Sender ids are internal numbers; the API does not flag admin messages yet, so all bubbles share one style.
 */
export function ChatLog({ messages }: { messages: ChatMessage[] }) {
  const { t } = useT();
  const [original, setOriginal] = useState(false);
  if (messages.length === 0) return <Empty text={t("chat.empty")} />;
  const hasOriginal = messages.some((m) => m.originalBody);
  return (
    <View style={{ gap: space.sm }}>
      {hasOriginal ? (
        <Pressable
          accessibilityRole="switch"
          accessibilityState={{ checked: original }}
          onPress={() => setOriginal((v) => !v)}
        >
          <Txt variant="caption" style={{ textDecorationLine: "underline" }}>
            {t("claim.original")}
          </Txt>
        </Pressable>
      ) : null}
      {messages.map((m) => {
        return (
          <View
            key={m.id}
            style={{ backgroundColor: color.light.paper, borderRadius: radius.lg, padding: space.md, gap: 2 }}
          >
            <Txt>{m.body}</Txt>
            {original && m.originalBody ? (
              <Txt variant="caption" dim>
                {m.originalBody}
              </Txt>
            ) : null}
            <Txt variant="caption" faint>{`#${m.senderId} · ${kstStamp(m.createdAt)}`}</Txt>
          </View>
        );
      })}
    </View>
  );
}
