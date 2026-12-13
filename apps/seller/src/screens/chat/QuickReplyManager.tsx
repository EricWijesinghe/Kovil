import { useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import {
  QUICK_REPLY_MAX,
  QUICK_REPLY_MAX_LENGTH,
  addQuickReply,
  deleteQuickReply,
  newReplyError,
  type QuickReply,
} from "../../quickReplies";
import { useT } from "../../i18n";
import type { SellerSession } from "../../session";
import { Button } from "../../ui/Button";

interface Props {
  readonly session: SellerSession;
  readonly replies: readonly QuickReply[];
  readonly onClose: () => void;
}

/** "자주 쓰는 답변 관리" panel (S-26). Lives inside the composer form, so it uses no nested form. */
export function QuickReplyManager({ session, replies, onClose }: Props) {
  const { t } = useT();
  const queryClient = useQueryClient();
  const [body, setBody] = useState("");
  const [touched, setTouched] = useState(false);
  const refresh = () => queryClient.invalidateQueries({ queryKey: ["seller", "quick-replies"] });
  const add = useMutation({
    mutationFn: (text: string) => addQuickReply(session, text),
    onSuccess: () => {
      setBody("");
      setTouched(false);
      return refresh();
    },
  });
  const remove = useMutation({ mutationFn: (id: string) => deleteQuickReply(session, id), onSuccess: refresh });
  const error = newReplyError(body, replies.length);
  const submit = () => {
    setTouched(true);
    if (error === null && !add.isPending) add.mutate(body);
  };

  return (
    <section aria-label={t("chat.quick.title")} className="flex flex-col gap-2 rounded-[10px] border border-[#eeeeee] bg-white p-3">
      <div className="flex items-center justify-between">
        <h3 className="text-sm font-semibold">{t("chat.quick.title")}</h3>
        <span className="text-xs text-[#888888]">
          {replies.length}/{QUICK_REPLY_MAX}
        </span>
      </div>
      {replies.length === 0 ? (
        <p className="text-xs text-[#888888]">{t("chat.quick.empty")}</p>
      ) : (
        <ul className="flex flex-col gap-1">
          {replies.map((reply) => (
            <li key={reply.id} className="flex items-start justify-between gap-2 text-sm">
              <span className="whitespace-pre-wrap break-words">{reply.body}</span>
              <button
                type="button"
                disabled={remove.isPending}
                onClick={() => remove.mutate(reply.id)}
                className="shrink-0 text-xs text-[#F04438]"
              >
                {t("chat.quick.delete")}
              </button>
            </li>
          ))}
        </ul>
      )}
      <textarea
        aria-label={t("chat.quick.addLabel")}
        value={body}
        maxLength={QUICK_REPLY_MAX_LENGTH}
        onChange={(e) => setBody(e.target.value)}
        placeholder={t("chat.quick.addHint")}
        rows={2}
        className="resize-none rounded-[10px] border border-[#dddddd] p-2 text-sm"
      />
      {touched && error !== null && (
        <span role="alert" className="text-xs text-red-600">
          {t(`chat.quick.err.${error}`)}
        </span>
      )}
      {(add.isError || remove.isError) && (
        <span role="alert" className="text-xs text-red-600">
          {t("chat.quick.saveError")}
        </span>
      )}
      <div className="flex justify-end gap-2">
        <Button type="button" size="sm" variant="outline" onClick={onClose}>
          {t("chat.quick.close")}
        </Button>
        <Button type="button" size="sm" disabled={add.isPending} onClick={submit}>
          {t("chat.quick.add")}
        </Button>
      </div>
    </section>
  );
}
