import { Button, Field, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { inspectReturn, type ReturnKind } from "../api/sellerOps";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { validateInspectionNote } from "./returns";
import { useSellerAction } from "./useSellerAction";

/** Record the inspection result of received goods; a passed RETURN triggers the refund. */
export function InspectionActions({ id, kind, onChanged }: { id: string; kind: ReturnKind; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const { busy, failed, run } = useSellerAction(onChanged);
  const [note, setNote] = useState("");
  const [error, setError] = useState<string | null>(null);

  const passedLabel = kind === "EXCHANGE" ? "sellerOps.returns.inspectPassedExchange" : "sellerOps.returns.inspectPassed";
  const submit = (passed: boolean) => {
    const problem = validateInspectionNote(note);
    setError(problem);
    if (problem || !token) return;
    void run(() => inspectReturn(token, id, { passed, note: note.trim() || undefined }));
  };

  return (
    <>
      <Field label={t("sellerOps.returns.inspectionNote")} value={note} multiline maxLength={500}
        error={error ? t(error) : undefined} onChangeText={setNote} />
      <Button label={t(passedLabel)} busy={busy} onPress={() => submit(true)} />
      <Button label={t("sellerOps.returns.inspectFailed")} kind="danger" busy={busy} onPress={() => submit(false)} />
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
    </>
  );
}
