import { Button, Chip, Empty, Failed, listEntering, ListSkeleton, Screen, Txt, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import Animated, { useReducedMotion } from "react-native-reanimated";
import type { QuestionView } from "../../../api/qna";
import { useT } from "../../../i18n";
import { SellerQuestionCard } from "../../qna/SellerQuestionCard";
import { answerSellerQuestion, listSellerQuestions } from "../../qna/sellerQnaApi";
import { useSession } from "../../../session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: QuestionView[]; cursor: string | null };

/** Seller inbox of product questions on my products; answers notify the asker. */
export default function SellerQnaScreen() {
  const { t } = useT();
  const { token } = useSession();
  const reduced = useReducedMotion() ?? false;
  const [unansweredOnly, setUnansweredOnly] = useState(true);
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    setState({ status: "loading" });
    listSellerQuestions(token, unansweredOnly)
      .then((page) => setState({ status: "ready", items: page.items, cursor: page.nextCursor }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, unansweredOnly]);

  const loadMore = () => {
    if (!token || state.status !== "ready" || !state.cursor) return;
    listSellerQuestions(token, unansweredOnly, state.cursor)
      .then((page) => setState({ status: "ready", items: [...state.items, ...page.items], cursor: page.nextCursor }))
      .catch(() => setState({ status: "error" }));
  };

  const answer = async (id: string, body: string) => {
    if (!token) return;
    await answerSellerQuestion(token, id, body);
    load();
  };

  return (
    <Screen>
      <Txt variant="title">{t("qna.seller.title")}</Txt>
      <View style={{ flexDirection: "row", gap: space.sm }}>
        <Chip label={t("qna.seller.unanswered")} selected={unansweredOnly} onPress={() => setUnansweredOnly(true)} />
        <Chip label={t("qna.seller.all")} selected={!unansweredOnly} onPress={() => setUnansweredOnly(false)} />
      </View>
      {state.status === "loading" ? <ListSkeleton rows={3} /> : null}
      {state.status === "error" ? <Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /> : null}
      {state.status === "ready" && state.items.length === 0 ? <Empty text={t("qna.seller.empty")} /> : null}
      {state.status === "ready"
        ? state.items.map((q, i) => (
          <Animated.View key={q.id} entering={listEntering(i, reduced)}>
            <SellerQuestionCard question={q} onAnswer={(body) => answer(q.id, body)} />
          </Animated.View>
        ))
        : null}
      {state.status === "ready" && state.cursor ? <Button kind="glass" label={t("qna.more")} onPress={loadMore} /> : null}
    </Screen>
  );
}
