import { space, Txt } from "@kovil/ui";
import { useQuery } from "@tanstack/react-query";
import { Image } from "expo-image";
import { router, useLocalSearchParams } from "expo-router";
import { useState } from "react";
import { ScrollView, View } from "react-native";
import { TAKEDOWN_REASONS, type ReviewDetail, type TakedownReason } from "../../../src/api/ops";
import { useAction } from "../../../src/hooks";
import { useT } from "../../../src/i18n";
import { groupDigits } from "../../../src/i18n/translate";
import { qk } from "../../../src/queryKeys";
import { validTakedown } from "../../../src/rules/forms";
import { kstStamp } from "../../../src/rules/time";
import { opsApi } from "../../../src/services";
import { ConfirmSheet } from "../../../src/ui/ConfirmSheet";
import { SectionScreen } from "../../../src/ui/Gate";
import { AButton, Panel, Status, Warn } from "../../../src/ui/Kit";
import { ErrorBox, QueryView } from "../../../src/ui/States";

/** A-05/A-06 review detail: images, translated text, approve (optimistic lock), reject, or delete with a coded reason. */
export default function ProductDetail() {
  const { t } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  const q = useQuery({ queryKey: qk.product(id), queryFn: () => opsApi.reviewDetail(id) });
  return (
    <SectionScreen
      section="review"
      title={t("sec.review")}
      onRefresh={() => void q.refetch()}
      refreshing={q.isRefetching}
    >
      <QueryView q={q}>{(p) => <Detail p={p} />}</QueryView>
    </SectionScreen>
  );
}

function Detail({ p }: { p: ReviewDetail }) {
  const { t, code } = useT();
  const [sheet, setSheet] = useState<"reject" | "delete" | null>(null);
  const refresh = [qk.product(p.id), qk.reviewAll, qk.dashboard];
  const approve = useAction(opsApi.approveProduct, refresh);
  const reject = useAction(opsApi.rejectProduct, refresh);
  const takedown = useAction(opsApi.takedownProduct, refresh);
  const pending = p.status === "PENDING_REVIEW";
  return (
    <>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.sm }}>
        {p.images.map((uri) => (
          <Image
            key={uri}
            source={{ uri }}
            style={{ width: 150, height: 188, borderRadius: 6 }}
            contentFit="cover"
          />
        ))}
      </ScrollView>
      <Panel>
        <Status label={code("review.status.", p.status)} tone={p.status === "LIVE" ? "green" : "amber"} />
        <Txt variant="title">{p.title}</Txt>
        <Txt variant="caption" dim>{`${p.shopName} · ${kstStamp(p.submittedAt)} · ${p.sourceLocale}`}</Txt>
        <Txt style={{ fontWeight: "800" }}>{t("c.krw", { amount: groupDigits(p.priceKrw) })}</Txt>
        {p.categoryName ? <Txt variant="caption">{p.categoryName}</Txt> : null}
        <Txt>{p.description}</Txt>
      </Panel>
      {approve.isError ? <ErrorBox error={approve.error} /> : null}
      {pending ? (
        <View style={{ flexDirection: "row", gap: space.sm }}>
          <View style={{ flex: 1 }}>
            <AButton kind="o" label={t("seller.reject")} onPress={() => setSheet("reject")} />
          </View>
          <View style={{ flex: 1 }}>
            <AButton
              label={t("review.approve")}
              busy={approve.isPending}
              onPress={() => approve.mutate([p.id, p.updatedAt])}
            />
          </View>
        </View>
      ) : null}
      {p.status !== "TAKEN_DOWN" ? (
        <AButton kind="redO" label={t("review.delete")} onPress={() => setSheet("delete")} />
      ) : null}
      <ConfirmSheet
        visible={sheet === "reject"}
        title={t("seller.reject")}
        confirmLabel={t("seller.reject")}
        onClose={() => setSheet(null)}
        onConfirm={({ text }) => reject.mutateAsync([p.id, text.trim()])}
      />
      <ConfirmSheet<TakedownReason>
        visible={sheet === "delete"}
        danger
        title={t("review.deleteTitle")}
        confirmLabel={t("review.delete")}
        onClose={() => setSheet(null)}
        options={TAKEDOWN_REASONS.map((r) => ({ key: r, label: t(`takedown.${r}`) }))}
        textLabel={t("review.memo")}
        textOptional
        valid={({ choice, text }) => validTakedown(choice, text)}
        onConfirm={async ({ choice, text }) => {
          if (choice === "") return;
          await takedown.mutateAsync([p.id, choice, text.trim() || undefined]);
          router.back();
        }}
      >
        <Warn text={t("review.deleteWarn")} />
      </ConfirmSheet>
    </>
  );
}
