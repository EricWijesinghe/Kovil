import { Button, Chip, Empty, Failed, Loading, Screen, Txt, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import type { QuestionView } from "../../../src/api/qna";
import { useT } from "../../../src/i18n";
import { SellerQuestionCard } from "../../../src/seller/qna/SellerQuestionCard";
import { answerSellerQuestion, listSellerQuestions } from "../../../src/seller/qna/sellerQnaApi";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: QuestionView[]; cursor: string | null };

/** Seller inbox of product questions on my products; answers notify the asker. */
export default function SellerQnaScreen() {
  const { t } = useT();
  const { token } = useSession();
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
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? <Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /> : null}
      {state.status === "ready" && state.items.length === 0 ? <Empty text={t("qna.seller.empty")} /> : null}
      {state.status === "ready"
        ? state.items.map((q) => <SellerQuestionCard key={q.id} question={q} onAnswer={(body) => answer(q.id, body)} />)
        : null}
      {state.status === "ready" && state.cursor ? <Button kind="glass" label={t("qna.more")} onPress={loadMore} /> : null}
    </Screen>
  );
}
