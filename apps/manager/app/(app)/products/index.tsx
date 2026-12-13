import { space, Txt } from "@kovil/ui";
import { Image } from "expo-image";
import { router } from "expo-router";
import { useState } from "react";
import { Pressable, View } from "react-native";
import type { ReviewItem } from "../../../src/api/ops";
import { useT } from "../../../src/i18n";
import { groupDigits } from "../../../src/i18n/translate";
import { qk } from "../../../src/queryKeys";
import { kstDay, kstStamp } from "../../../src/rules/time";
import { opsApi } from "../../../src/services";
import { SectionScreen } from "../../../src/ui/Gate";
import { Row, Status, Tabs } from "../../../src/ui/Kit";
import { Paged, usePaged } from "../../../src/ui/Paged";

const DAY_MS = 24 * 60 * 60 * 1000;

/** a-today: products registered (or edited) on a KST day, default today. Each opens review and delete. */
export default function ProductReview() {
  const { t, code } = useT();
  const [offset, setOffset] = useState(0);
  const [edited, setEdited] = useState(false);
  const day = kstDay(new Date(Date.now() - offset * DAY_MS));
  const q = usePaged(qk.review(day, edited), (cursor) => opsApi.reviewQueue(day, edited, cursor));
  const tabs = [
    { key: "today" as const, label: t("review.today") },
    { key: "edited" as const, label: t("review.edited") },
  ];
  return (
    <SectionScreen
      section="review"
      title={t("sec.review")}
      padded={false}
      onRefresh={() => void q.refetch()}
      refreshing={q.isRefetching}
      header={
        <Tabs tabs={tabs} value={edited ? "edited" : "today"} onChange={(k) => setEdited(k === "edited")} />
      }
    >
      <View
        style={{
          flexDirection: "row",
          alignItems: "center",
          justifyContent: "space-between",
          padding: space.lg,
        }}
      >
        <Pressable accessibilityRole="button" onPress={() => setOffset((o) => o + 1)}>
          <Txt variant="caption" dim>
            {t("review.prevDay")}
          </Txt>
        </Pressable>
        <Txt variant="title">{day}</Txt>
        <Pressable
          accessibilityRole="button"
          disabled={offset === 0}
          onPress={() => setOffset((o) => Math.max(0, o - 1))}
        >
          <Txt variant="caption" faint={offset === 0} dim>
            {t("review.nextDay")}
          </Txt>
        </Pressable>
      </View>
      <Paged q={q} render={(p) => <ProductRow key={p.id} p={p} label={code("review.status.", p.status)} />} />
    </SectionScreen>
  );
}

function ProductRow({ p, label }: { p: ReviewItem; label: string }) {
  const { t } = useT();
  return (
    <Row
      title={p.title}
      onPress={() => router.push(`/products/${encodeURIComponent(p.id)}` as never)}
      sub={[
        `${p.shopName} · ${kstStamp(p.submittedAt)}`,
        `${t("c.krw", { amount: groupDigits(p.priceKrw) })}${p.categoryName ? ` · ${p.categoryName}` : ""}`,
      ]}
      trailing={
        <View style={{ alignItems: "flex-end", gap: 4 }}>
          {p.thumbnailUrl ? (
            <Image
              source={{ uri: p.thumbnailUrl }}
              style={{ width: 48, height: 60, borderRadius: 4 }}
              contentFit="cover"
            />
          ) : null}
          <Status
            label={label}
            tone={p.status === "LIVE" ? "green" : p.status === "TAKEN_DOWN" ? "gray" : "amber"}
          />
        </View>
      }
    />
  );
}
