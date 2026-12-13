import { Button, GlassCard, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import type { SellerApplication } from "../../api/sellerMoney";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { uploadSellerDocument, type PickedDocument, type SellerDocType } from "../wizard/sellerDocuments";
import { canReapply, documentSlots, type DocumentSlot } from "./slotModel";
import { pickDocumentImage } from "./pickDocumentImage";
import { useDocRejectStrings } from "./useDocRejectStrings";

/**
 * S-02: each onboarding document with its red one-line rejection reason next to it, a per-slot
 * "다시 올리기", and 재신청하기 once nothing is still rejected.
 */
export function DocumentSlots({ application, onChanged, onReapply, pick = pickDocumentImage }: {
  application: SellerApplication;
  onChanged: () => void;
  onReapply?: (() => void) | undefined;
  pick?: () => Promise<PickedDocument | null>;
}) {
  const { t } = useT();
  const ready = useDocRejectStrings();
  const { token } = useSession();
  const [busyDoc, setBusyDoc] = useState<SellerDocType | null>(null);
  const [failedDoc, setFailedDoc] = useState<SellerDocType | null>(null);
  if (!ready) return null;

  const reupload = async (docType: SellerDocType) => {
    setFailedDoc(null);
    try {
      const file = await pick();
      if (!file) return;
      setBusyDoc(docType);
      await uploadSellerDocument(token, docType, file);
      onChanged();
    } catch {
      setFailedDoc(docType);
    } finally {
      setBusyDoc(null);
    }
  };

  const reapplyReady = canReapply(application);
  return (
    <GlassCard strong>
      <Txt variant="bodyLg" style={styles.heading}>{t("sellerDocReject.title")}</Txt>
      <Txt variant="caption" dim>{t("sellerDocReject.intro")}</Txt>
      {documentSlots(application).map((slot) => (
        <SlotRow key={slot.docType} slot={slot} busy={busyDoc === slot.docType} failed={failedDoc === slot.docType}
          onReupload={() => void reupload(slot.docType)} />
      ))}
      {onReapply ? (
        <View style={styles.reapply}>
          {reapplyReady ? null : <Txt variant="caption" dim>{t("sellerDocReject.reapplyHint")}</Txt>}
          <Button label={t("sellerDocReject.reapply")} disabled={!reapplyReady} onPress={onReapply} />
        </View>
      ) : null}
    </GlassCard>
  );
}

function SlotRow({ slot, busy, failed, onReupload }: { slot: DocumentSlot; busy: boolean; failed: boolean; onReupload: () => void }) {
  const { t } = useT();
  const rejected = slot.state === "REJECTED";
  return (
    <View style={styles.slot} accessibilityLabel={`${t(`sellerDocReject.doc.${slot.docType}`)} ${t(`sellerDocReject.state.${slot.state}`)}`}>
      <View style={styles.slotHead}>
        <Txt style={styles.slotName}>{t(`sellerDocReject.doc.${slot.docType}`)}</Txt>
        <Txt variant="caption" tone={rejected ? color.danger : undefined} dim={!rejected}>{t(`sellerDocReject.state.${slot.state}`)}</Txt>
        {slot.canReupload ? <Button label={t("sellerDocReject.reupload")} kind="glass" busy={busy} onPress={onReupload} /> : null}
      </View>
      {slot.reason ? <Txt variant="caption" tone={color.danger}>{slot.reason}</Txt> : null}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("sellerDocReject.uploadFailed")}</Txt> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  heading: { fontWeight: "700", marginBottom: space.xs },
  slot: { gap: space.xs, paddingVertical: space.sm, borderBottomColor: color.textFaint, borderBottomWidth: StyleSheet.hairlineWidth },
  slotHead: { flexDirection: "row", alignItems: "center", gap: space.sm },
  slotName: { flex: 1 },
  reapply: { gap: space.xs, marginTop: space.sm },
});
