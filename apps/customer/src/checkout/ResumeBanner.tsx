import { Glass, Txt, formatKrw, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { Pressable, View } from "react-native";
import { listResumableCheckouts } from "../api/commerce";
import type { ResumableCheckout } from "../api/commerceTypes";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";

/** Home band for an unpaid order: tapping it opens the re-check screen, not a new checkout. */
export function ResumeBanner() {
  const { t } = useT();
  const { token } = useSession();
  const [open, setOpen] = useState<ResumableCheckout | null>(null);

  useEffect(() => {
    if (!token) return;
    void listResumableCheckouts(token)
      .then((list) => setOpen(list[0] ?? null))
      .catch(() => setOpen(null));
  }, [token]);

  if (!open) return null;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={t("resume.banner.title")}
      onPress={() => router.push({ pathname: "/(shop)/checkout/resume", params: { orderId: open.orderId } })}
    >
      <Glass radius={radius.lg} style={{ padding: space.md, flexDirection: "row", alignItems: "center", gap: space.sm }}>
        <View style={{ flex: 1 }}>
          <Txt variant="bodyLg">{t("resume.banner.title")}</Txt>
          <Txt variant="caption" dim>{t(open.couponApplied ? "resume.banner.couponKept" : "resume.banner.amount", { amount: formatKrw(open.totalKrw) })}</Txt>
        </View>
      </Glass>
    </Pressable>
  );
}
