import { Button, Screen, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { lazy, Suspense, useState } from "react";
import { StyleSheet, View } from "react-native";
import { GuestSignupBand } from "../../../src/auth/GuestSignupBand";
import { listMyInvitations } from "../../../src/api/sellerStaff";
import { useAsyncData } from "../../../src/seller/money/useAsyncData";
import { signInHref } from "../../../src/auth/signInHref";
import { useT } from "../../../src/i18n";
import { MenuRow } from "../../../src/profile/MenuRow";
import { MyStats } from "../../../src/mypage/MyStats";
import { useSession } from "../../../src/session/SessionProvider";

// The sheet and its currency rows load on first tap, keeping the eager home bundle under budget.
const LanguageSheet = lazy(() =>
  import("../../../src/i18n/LanguageSheet").then((m) => ({ default: m.LanguageSheet })),
);

/** My (prototype v1.3 c-my): profile head, then a list of rows. Guests see sign-in, sign-up, legal and language. */
export default function ProfileScreen() {
  const { t, locale } = useT();
  const { me, token, hasRole, end } = useSession();
  const invitations = useAsyncData(listMyInvitations, me ? token : undefined);
  const [picking, setPicking] = useState(false);
  const legal = () => router.push("/(shop)/settings/legal");
  // Newcomer kit and USIM/eSIM left Home (prototype v1.3); My keeps them reachable.
  const entries = (
    <>
      <MenuRow icon="gift-outline" label={t("newcomer.hub.title")} onPress={() => router.push("/newcomer")} />
      <MenuRow icon="phone-portrait-outline" label={t("telecom.title")} onPress={() => router.push("/telecom")} />
    </>
  );
  const language = (
    <MenuRow icon="globe-outline" label={t("shop.language")} value={t(`shop.localeName.${locale}`)} onPress={() => setPicking(true)} />
  );
  return (
    <Screen>
      <Txt variant="title">{t("shop.tabMy")}</Txt>
      {me && token ? <MyStats token={token} /> : null}
      {me ? (
        <>
          <View style={styles.head}>
            <Txt variant="bodyLg">{me.name}</Txt>
          </View>
          {hasRole("SELLER") ? (
            <MenuRow icon="storefront-outline" label={t("shop.sellerMode")} onPress={() => router.push("/(seller)/dashboard")} />
          ) : null}
          <MenuRow icon="person-outline" label={t("mypage.profile.account")} onPress={() => router.push("/(shop)/account")} />
          <MenuRow icon="location-outline" label={t("mypage.profile.addresses")} onPress={() => router.push("/(shop)/account/addresses")} />
          <MenuRow icon="document-text-outline" label={t("mypage.profile.posts")} onPress={() => router.push("/(shop)/my-posts")} />
          <MenuRow icon="return-down-back-outline" label={t("returns.title")} onPress={() => router.push("/(shop)/returns")} />
          <MenuRow icon="wallet-outline" label={t("points.title")} onPress={() => router.push("/(shop)/points")} />
          <MenuRow icon="gift-outline" label={t("referral.title")} onPress={() => router.push("/(shop)/referral")} />
          <MenuRow icon="ticket-outline" label={t("promo.wallet.title")} onPress={() => router.push("/(shop)/coupons")} />
          <MenuRow icon="heart-outline" label={t("likes.title")} onPress={() => router.push("/(shop)/likes")} />
          <MenuRow icon="people-outline" label={t("likes.followTitle")} onPress={() => router.push("/(shop)/following")} />
          <MenuRow icon="mail-outline" label={t("inbox.title")} onPress={() => router.push("/(shop)/inbox")} />
          <MenuRow icon="flash-outline" label={t("timeDeal.title")} onPress={() => router.push("/(shop)/deals")} />
          <MenuRow icon="resize-outline" label={t("fit.title")} onPress={() => router.push("/(shop)/settings/fit-profile")} />
          <MenuRow icon="notifications-outline" label={t("notify.title")} onPress={() => router.push("/(shop)/settings/notifications")} />
          <MenuRow icon="help-circle-outline" label={t("support.helpTitle")} onPress={() => router.push("/(shop)/support")} />
          {invitations.state.status === "ready" && invitations.state.data.length > 0 ? (
            <MenuRow icon="mail-open-outline" label={t("sellerStaff.invitations.entry")} onPress={() => router.push("/(seller)/invitations")} />
          ) : null}
          <MenuRow icon="settings-outline" label={t("mypage.profile.settings")} onPress={() => router.push("/(shop)/settings")} />
          <MenuRow icon="document-outline" label={t("legal.title")} onPress={legal} />
          {entries}
          {language}
          <MenuRow icon="log-out-outline" label={t("shop.signOut")} onPress={end} />
        </>
      ) : (
        <>
          <Txt dim>{t("shop.signInPrompt")}</Txt>
          <Button label={t("shop.signIn")} onPress={() => router.push(signInHref("/(shop)/(tabs)/profile"))} />
          <GuestSignupBand />
          {entries}
          <MenuRow icon="document-outline" label={t("legal.title")} onPress={legal} />
          {language}
        </>
      )}
      {picking ? (
        <Suspense fallback={null}>
          <LanguageSheet visible onClose={() => setPicking(false)} />
        </Suspense>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  head: { gap: space.sm, paddingVertical: space.md, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: color.line },
});
