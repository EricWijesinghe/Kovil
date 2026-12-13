import { space } from "@kovil/ui";
import { useQuery } from "@tanstack/react-query";
import { useLocalSearchParams } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { useAction } from "../../../src/hooks";
import { useT } from "../../../src/i18n";
import { qk } from "../../../src/queryKeys";
import { ADMIN_REPLY_MAX, validReply } from "../../../src/rules/forms";
import { csApi } from "../../../src/services";
import { ChatLog } from "../../../src/screens/ChatLog";
import { SectionScreen } from "../../../src/ui/Gate";
import { Input } from "../../../src/ui/Input";
import { AButton } from "../../../src/ui/Kit";
import { ErrorBox, QueryView } from "../../../src/ui/States";

/** Joins an escalated thread as KOVIL 고객센터: history with originals, and a reply translated for both sides. */
export default function ChatThread() {
  const { t, locale } = useT();
  const { threadId } = useLocalSearchParams<{ threadId: string }>();
  const [draft, setDraft] = useState("");
  const q = useQuery({
    queryKey: qk.thread(threadId, locale),
    queryFn: () => csApi.threadMessages(threadId, locale),
  });
  const reply = useAction(csApi.reply, [qk.thread(threadId, locale), qk.escalations, qk.dashboard]);
  return (
    <SectionScreen
      section="chatEscalations"
      title={t("sec.chatEscalations")}
      onRefresh={() => void q.refetch()}
      refreshing={q.isRefetching}
    >
      <QueryView q={q}>{(messages) => <ChatLog messages={messages} />}</QueryView>
      <View style={{ gap: space.sm }}>
        <Input
          testID="chat-reply"
          placeholder={t("chat.replyPlaceholder")}
          value={draft}
          onChangeText={setDraft}
          multiline
          maxLength={ADMIN_REPLY_MAX}
        />
        {reply.isError ? <ErrorBox error={reply.error} /> : null}
        <AButton
          label={t("c.send")}
          busy={reply.isPending}
          disabled={!validReply(draft)}
          onPress={() => reply.mutate([threadId, draft.trim()], { onSuccess: () => setDraft("") })}
        />
      </View>
    </SectionScreen>
  );
}
