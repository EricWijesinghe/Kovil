import { Button, Chip, GlassCard, GlassSheet, Press, Screen, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { LOCALES, type Locale } from "../../../src/i18n/resolve";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

/** Account hub: language picker (21 locales, ADR-029), sign-in state, seller entry only for SELLER role. */
export default function ProfileScreen() {
  const { t, locale, setLocale } = useT();
  const { me, hasRole, end } = useSession();
  const [picking, setPicking] = useState(false);
  const pick = (l: Locale) => { setLocale(l); setPicking(false); };
  return (
    <Screen>
      <Txt variant="title">{t("shop.account")}</Txt>
      <GlassCard>
        {me ? (
          <>
            <Txt variant="bodyLg">{me.name}</Txt>
            <Button label={t("mypage.profile.account")} kind="glass" onPress={() => router.push("/(shop)/account")} />
            <Button label={t("mypage.profile.addresses")} kind="glass" onPress={() => router.push("/(shop)/account/addresses")} />
            <Button label={t("mypage.profile.posts")} kind="glass" onPress={() => router.push("/(shop)/my-posts")} />
            <Button label={t("notify.title")} kind="glass" onPress={() => router.push("/(shop)/settings/notifications")} />
            <Button label={t("returns.title")} kind="glass" onPress={() => router.push("/(shop)/returns")} />
            <Button label={t("points.title")} kind="glass" onPress={() => router.push("/(shop)/points")} />
            <Button label={t("referral.title")} kind="glass" onPress={() => router.push("/(shop)/referral")} />
            <Button label={t("promo.wallet.title")} kind="glass" onPress={() => router.push("/(shop)/coupons")} />
            <Button label={t("likes.title")} kind="glass" onPress={() => router.push("/(shop)/likes")} />
            <Button label={t("likes.followTitle")} kind="glass" onPress={() => router.push("/(shop)/following")} />
            <Button label={t("inbox.title")} kind="glass" onPress={() => router.push("/(shop)/inbox")} />
            <Button label={t("timeDeal.title")} kind="glass" onPress={() => router.push("/(shop)/deals")} />
            <Button label={t("fit.title")} kind="glass" onPress={() => router.push("/(shop)/settings/fit-profile")} />
            <Button label={t("legal.title")} kind="glass" onPress={() => router.push("/(shop)/settings/legal")} />
            <Button label={t("support.helpTitle")} kind="glass" onPress={() => router.push("/(shop)/support")} />
            <Button label={t("shop.signOut")} kind="glass" onPress={end} />
          </>
        ) : (
          <>
            <Txt dim>{t("shop.signInPrompt")}</Txt>
            <Button label={t("shop.signIn")} onPress={() => router.push("/(auth)/sign-in")} />
          </>
        )}
      </GlassCard>
      {hasRole("SELLER") ? (
        <Press onPress={() => router.push("/(seller)/dashboard")} accessibilityLabel={t("shop.sellerMode")}>
          <GlassCard><Txt variant="bodyLg">{t("shop.sellerMode")}</Txt></GlassCard>
        </Press>
      ) : null}
      <Press onPress={() => router.push("/(shop)/settings")} accessibilityLabel={t("mypage.profile.settings")}>
        <GlassCard><Txt variant="bodyLg">{t("mypage.profile.settings")}</Txt></GlassCard>
      </Press>
      <Press onPress={() => setPicking(true)} accessibilityLabel={t("shop.language")}>
        <GlassCard>
          <Txt variant="caption" dim>{t("shop.language")}</Txt>
          <Txt variant="bodyLg">{t(`shop.localeName.${locale}`)}</Txt>
        </GlassCard>
      </Press>
      <GlassSheet visible={picking} onClose={() => setPicking(false)}>
        <Txt variant="title">{t("shop.language")}</Txt>
        <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
          {LOCALES.map((l) => (
            <Chip key={l} label={t(`shop.localeName.${l}`)} selected={l === locale} onPress={() => pick(l)} />
          ))}
        </View>
      </GlassSheet>
    </Screen>
  );
}
