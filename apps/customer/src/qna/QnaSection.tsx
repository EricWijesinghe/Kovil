import { Badge, Button, Failed, GlassCard, Loading, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { View } from "react-native";
import type { QuestionView } from "../api/qna";
import { useT } from "../i18n";
import { useLoginGate } from "../auth/LoginSheet";
import { useSession } from "../session/SessionProvider";
import { useProductQuestions } from "./useProductQuestions";

/** Product page Q&A: paged public questions, secret ones masked, and an ask entry for signed-in users. */
export function QnaSection({ productId }: { productId: string }) {
  const { t, locale } = useT();
  const { token } = useSession();
  const qna = useProductQuestions(productId, locale);
  const requireLogin = useLoginGate();

  const ask = () => (token ? router.push(`/qna/ask/${productId}`) : requireLogin(`/qna/ask/${productId}`));

  return (
    <View style={{ gap: space.md }} accessibilityLabel={t("qna.title")}>
      <Txt variant="title">{t("qna.title")}</Txt>
      {qna.loading ? <Loading /> : null}
      {!qna.loading && qna.error && qna.items.length === 0 ? (
        <Failed text={t("qna.loadError")} retryLabel={t("qna.retry")} onRetry={qna.reload} />
      ) : null}
      {!qna.loading && !qna.error && qna.items.length === 0 ? <Txt dim>{t("qna.empty")}</Txt> : null}
      {qna.items.map((q) => <QuestionCard key={q.id} question={q} />)}
      {qna.hasMore ? <Button kind="glass" label={t("qna.more")} onPress={qna.loadMore} /> : null}
      <Button kind="glass" icon="chatbubble-ellipses" label={t("qna.ask")} onPress={ask} />
    </View>
  );
}

function QuestionCard({ question: q }: { question: QuestionView }) {
  const { t } = useT();
  const masked = q.secret && q.body === null;
  return (
    <GlassCard>
      <View style={{ gap: space.xs }} accessible accessibilityRole="text">
        <View style={{ flexDirection: "row", gap: space.sm, alignItems: "center" }}>
          <Badge label={q.status === "ANSWERED" ? t("qna.answered") : t("qna.waiting")} />
          {q.secret ? <Badge label={t("qna.secret")} /> : null}
        </View>
        <Txt>{masked ? t("qna.secretBody") : q.body}</Txt>
        {q.answer ? (
          <Txt dim accessibilityLabel={t("qna.answerLabel")}>{`${t("qna.answerPrefix")} ${q.answer}`}</Txt>
        ) : null}
      </View>
    </GlassCard>
  );
}
