import { useState, type ChangeEvent } from "react";
import { useT } from "../i18n";
import type { SellerSession } from "../session";
import { DOC_ACCEPT, checkDocFile, type DocType } from "./documentRules";
import { documentErrorKey, uploadSellerDocument, type UploadStage } from "./documentUpload";

type SlotState =
  | { readonly phase: "idle" }
  | { readonly phase: "busy"; readonly stage: UploadStage }
  | { readonly phase: "attached" }
  | { readonly phase: "error"; readonly key: string };

interface Props {
  readonly session: SellerSession;
  readonly docType: DocType;
  readonly onAttached: (docType: DocType) => void;
}

/** One document tile: pick a file, show upload progress, then the attached state or a per-slot error. */
export function DocumentSlot({ session, docType, onAttached }: Props) {
  const { t } = useT();
  const [state, setState] = useState<SlotState>({ phase: "idle" });
  const busy = state.phase === "busy";

  const onPick = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (file === undefined) return;
    const problem = checkDocFile(file);
    if (problem !== null) {
      setState({ phase: "error", key: problem });
      return;
    }
    setState({ phase: "busy", stage: { phase: "uploading", fraction: 0 } });
    try {
      await uploadSellerDocument(session, docType, file, (stage) => setState({ phase: "busy", stage }));
      setState({ phase: "attached" });
      onAttached(docType);
    } catch (error) {
      setState({ phase: "error", key: documentErrorKey(error) });
    }
  };

  const status =
    state.phase === "busy"
      ? state.stage.phase === "uploading"
        ? t("apply.documents.uploading", { percent: Math.round(state.stage.fraction * 100) })
        : t("apply.documents.processing")
      : state.phase === "attached"
        ? t("apply.documents.attached")
        : t("apply.documents.hint");

  return (
    <div className={`rounded-[10px] border p-3 ${state.phase === "attached" ? "border-[#1a7f37]" : "border-dashed border-[#cccccc]"}`}>
      <div className="flex items-center justify-between gap-3">
        <div>
          <b className="block text-sm">{t(`apply.documents.slot.${docType}`)}</b>
          <small className="block text-xs text-[#888888]">{status}</small>
        </div>
        <label
          className={`inline-flex h-8 shrink-0 cursor-pointer items-center rounded-[10px] border border-[#cccccc] bg-white px-2.5 text-xs font-bold text-ink ${busy ? "cursor-not-allowed opacity-40" : ""}`}
        >
          {state.phase === "attached" ? t("apply.documents.replace") : t("apply.documents.choose")}
          <input type="file" accept={DOC_ACCEPT} className="sr-only" disabled={busy} onChange={onPick} />
        </label>
      </div>
      {state.phase === "error" && (
        <p role="alert" className="mt-2 text-xs text-[#D92D20]">
          {t(`apply.documents.err.${state.key}`)}
        </p>
      )}
    </div>
  );
}
