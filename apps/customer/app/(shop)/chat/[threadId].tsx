import { Empty, Failed, ListSkeleton, Screen, Txt, Press, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router, useLocalSearchParams } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { ScrollView } from "react-native";
import { listChatMessages, listChatThreads, markChatRead, sendChatMessage, type ChatMessageView, type ChatThreadView } from "../../../src/api/sellerChat";
import { getProduct } from "../../../src/api/catalog";
import { uploadMediaAsset, type PickedFile } from "../../../src/api/mediaUpload";
import type { Product } from "../../../src/api/types";
import { ChatBubble } from "../../../src/chat/ChatBubble";
import { ChatComposer } from "../../../src/chat/ChatComposer";
import { ChatPhotoSheet } from "../../../src/chat/ChatPhotoSheet";
import { EscalationBanner, PendingPhotos, ProductPin } from "../../../src/chat/ChatRoomView";
import { MAX_CHAT_PHOTOS, isEscalated, validateBuyerDraft } from "../../../src/chat/buyerChat";
import { PICK_PHOTOS, TAKE_PHOTO } from "../../../src/chat/photoPicker";
import { supportReplyBy } from "../../../src/chat/productInquiry";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type RoomState =
  | { status: "loading" }
  | { status: "error" }
  | { status: "ready"; items: ChatMessageView[]; thread: ChatThreadView | undefined };

/** Buyer chat room: translated bubbles with the original on tap, photos (C-33), Kovil takeover banner (C-34). */
export default function BuyerChatRoomScreen() {
  const { t, locale } = useT();
  const { token, me } = useSession();
  const { threadId = "" } = useLocalSearchParams<{ threadId: string }>();
  const lang = locale;
  const [state, setState] = useState<RoomState>({ status: "loading" });
  const [draft, setDraft] = useState("");
  const [photos, setPhotos] = useState<PickedFile[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [openOriginals, setOpenOriginals] = useState<ReadonlySet<string>>(new Set());
  const [photoSheet, setPhotoSheet] = useState(false);
  const [product, setProduct] = useState<Product | undefined>(undefined);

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

  // The pinned product card is supplementary: a failed lookup leaves the room without it.
  const productId = state.status === "ready" ? state.thread?.productId ?? null : null;
  useEffect(() => {
    if (productId === null) return;
    let live = true;
    getProduct(String(productId), locale).then((p) => { if (live) setProduct(p); }).catch(() => undefined);
    return () => { live = false; };
  }, [productId, locale]);

  const addFrom = (pick: () => Promise<PickedFile[]>) => {
    pick()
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
      setPhotoSheet(false);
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

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("chat.room.back")}>
        <Ionicons name="chevron-back" size={24} />
      </Press>
      <Txt variant="title">{state.thread?.counterpartName ?? t("chat.title")}</Txt>
      {product ? <ProductPin product={product} onOpen={() => router.push(`/(shop)/product/${product.id}` as never)} /> : null}
      {state.thread && isEscalated(state.thread) ? <EscalationBanner replyBy={supportReplyBy(state.thread)} /> : null}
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
        canAttach={photos.length < MAX_CHAT_PHOTOS}
        onChange={(v) => { setDraft(v); setError(null); }} onAttach={() => setPhotoSheet(true)} onSend={() => void send()} />
      <ChatPhotoSheet visible={photoSheet} files={photos} busy={busy}
        onAlbum={() => addFrom(() => PICK_PHOTOS(MAX_CHAT_PHOTOS - photos.length))} onCamera={() => addFrom(TAKE_PHOTO)}
        onRemove={(uri) => setPhotos((prev) => prev.filter((f) => f.uri !== uri))}
        onSend={() => void send()} onClose={() => setPhotoSheet(false)} />
    </Screen>
  );
}
