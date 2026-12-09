import { Empty, Failed, ListSkeleton, Screen, Txt, Press, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router, useLocalSearchParams } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { ScrollView } from "react-native";
import { listChatMessages, listChatThreads, markChatRead, sendChatMessage, type ChatMessageView, type ChatThreadView } from "../../../src/api/sellerChat";
import { uploadMediaAsset, type PickedFile } from "../../../src/api/mediaUpload";
import { ChatBubble } from "../../../src/chat/ChatBubble";
import { ChatComposer } from "../../../src/chat/ChatComposer";
import { EscalationBanner, PendingPhotos } from "../../../src/chat/ChatRoomView";
import { MAX_CHAT_PHOTOS, isEscalated, validateBuyerDraft } from "../../../src/chat/buyerChat";
import { PICK_PHOTOS } from "../../../src/chat/photoPicker";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { GuestGate } from "../../../src/auth/GuestGate";

type RoomState =
  | { status: "loading" }
  | { status: "error" }
  | { status: "ready"; items: ChatMessageView[]; thread: ChatThreadView | undefined };

/** Buyer chat room: translated bubbles with the original on tap, photos (C-33), Kovil takeover banner (C-34). */
export default function BuyerChatRoomScreen() {
  const { t, locale } = useT();
  const { token, me } = useSession();
  const { threadId = "" } = useLocalSearchParams<{ threadId: string }>();
  const lang = locale === "ko" ? "ko" : "en";
  const [state, setState] = useState<RoomState>({ status: "loading" });
  const [draft, setDraft] = useState("");
  const [photos, setPhotos] = useState<PickedFile[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [openOriginals, setOpenOriginals] = useState<ReadonlySet<string>>(new Set());

  const load = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    Promise.all([listChatMessages(token, threadId, lang), listChatThreads(token, lang)])
      .then(([items, threads]) => {
        setState({ status: "ready", items, thread: threads.find((th) => th.id === threadId) });
        // Read mark is best effort; a failed mark leaves the unread dot until the next open.
        void markChatRead(token, threadId).catch(() => undefined);
      })
      .catch(() => setState({ status: "error" }));
  }, [token, threadId, lang]);
  useEffect(load, [load]);

  const attach = () => {
    if (!PICK_PHOTOS) return;
    PICK_PHOTOS(MAX_CHAT_PHOTOS - photos.length)
      .then((picked) => setPhotos((prev) => [...prev, ...picked].slice(0, MAX_CHAT_PHOTOS)))
      .catch(() => setError("buyerChat.errors.pickFailed"));
  };

  const send = async () => {
    const problem = validateBuyerDraft(draft, photos.length);
    setError(problem);
    if (problem || !token) return;
    setBusy(true);
    try {
      const mediaIds: string[] = [];
      for (const file of photos) mediaIds.push(await uploadMediaAsset(token, "CHAT", file));
      const sent = await sendChatMessage(token, threadId, draft.trim(), mediaIds);
      setDraft("");
      setPhotos([]);
      setState((s) => (s.status === "ready" ? { ...s, items: [...s.items, sent] } : s));
    } catch {
      setError("buyerChat.errors.sendFailed");
    } finally {
      setBusy(false);
    }
  };

  const toggleOriginal = (id: string) =>
    setOpenOriginals((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id); else next.add(id);
      return next;
    });

  if (!token) return <GuestGate text={t("chat.guest.body")} signInLabel={t("auth.signIn")} returnTo={`/(shop)/chat/${threadId}`} />;
  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("chat.room.back")}>
        <Ionicons name="chevron-back" size={24} />
      </Press>
      <Txt variant="title">{state.thread?.counterpartName ?? t("chat.title")}</Txt>
      {state.thread && isEscalated(state.thread) ? <EscalationBanner /> : null}
      <Txt variant="caption" dim>{t("chat.room.system")}</Txt>
      <ScrollView contentContainerStyle={{ gap: space.sm }}>
        {state.items.length === 0 ? <Empty text={t("chat.empty.body")} /> : null}
        {state.items.map((m) => (
          <ChatBubble key={m.id} message={m} mine={String(m.senderId) === String(me?.id)}
            showOriginal={openOriginals.has(m.id)} onToggleOriginal={() => toggleOriginal(m.id)} />
        ))}
      </ScrollView>
      <PendingPhotos files={photos} />
      <ChatComposer draft={draft} photoCount={photos.length} error={error} busy={busy}
        canAttach={PICK_PHOTOS !== undefined && photos.length < MAX_CHAT_PHOTOS}
        onChange={(v) => { setDraft(v); setError(null); }} onAttach={attach} onSend={() => void send()} />
    </Screen>
  );
}
