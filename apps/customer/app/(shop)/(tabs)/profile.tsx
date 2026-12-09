import { Button, GlassCard, Press, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { lazy, Suspense, useState } from "react";
import { GuestSignupBand } from "../../../src/auth/GuestSignupBand";
import { ProfileCounters } from "../../../src/profile/ProfileCounters";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

// The sheet and its currency rows load on first tap, keeping the eager home bundle under budget.
const LanguageSheet = lazy(() =>
  import("../../../src/i18n/LanguageSheet").then((m) => ({ default: m.LanguageSheet })),
);

/** Account hub: language picker (21 locales, ADR-029), sign-in state, seller entry only for SELLER role. Guests see sign-up, language and terms only (C-03). */
export default function ProfileScreen() {
  const { t, locale } = useT();
  const { me, token, hasRole, end } = useSession();
  const [picking, setPicking] = useState(false);
  return (
    <Screen>
      <Txt variant="title">{t("shop.account")}</Txt>
      <GlassCard>
        {me ? (
          <>
            <Txt variant="bodyLg">{me.name}</Txt>
<<<<<<< HEAD
            <Button label={t("order.list")} kind="glass" onPress={() => router.push("/(shop)/orders")} />
            <Button label={t("mypage.profile.account")} kind="glass" onPress={() => router.push("/(shop)/account")} />
            <Button label={t("mypage.profile.addresses")} kind="glass" onPress={() => router.push("/(shop)/account/addresses")} />
            <Button label={t("mypage.profile.posts")} kind="glass" onPress={() => router.push("/(shop)/my-posts")} />
            <Button label={t("notify.title")} kind="glass" onPress={() => router.push("/(shop)/settings/notifications")} />
=======
            {token ? <ProfileCounters token={token} /> : null}
            <Button
              label={t("mypage.profile.account")}
              kind="glass"
              onPress={() => router.push("/(shop)/account")}
            />
            <Button
              label={t("mypage.profile.addresses")}
              kind="glass"
              onPress={() => router.push("/(shop)/account/addresses")}
            />
            <Button
              label={t("mypage.profile.posts")}
              kind="glass"
              onPress={() => router.push("/(shop)/my-posts")}
            />
            <Button
              label={t("notify.title")}
              kind="glass"
              onPress={() => router.push("/(shop)/settings/notifications")}
            />
>>>>>>> origin/main
            <Button label={t("returns.title")} kind="glass" onPress={() => router.push("/(shop)/returns")} />
            <Button label={t("points.title")} kind="glass" onPress={() => router.push("/(shop)/points")} />
            <Button
              label={t("referral.title")}
              kind="glass"
              onPress={() => router.push("/(shop)/referral")}
            />
            <Button
              label={t("promo.wallet.title")}
              kind="glass"
              onPress={() => router.push("/(shop)/coupons")}
            />
            <Button label={t("likes.title")} kind="glass" onPress={() => router.push("/(shop)/likes")} />
            <Button
              label={t("likes.followTitle")}
              kind="glass"
              onPress={() => router.push("/(shop)/following")}
            />
            <Button label={t("inbox.title")} kind="glass" onPress={() => router.push("/(shop)/inbox")} />
            <Button label={t("timeDeal.title")} kind="glass" onPress={() => router.push("/(shop)/deals")} />
            <Button
              label={t("fit.title")}
              kind="glass"
              onPress={() => router.push("/(shop)/settings/fit-profile")}
            />
            <Button
              label={t("legal.title")}
              kind="glass"
              onPress={() => router.push("/(shop)/settings/legal")}
            />
            <Button
              label={t("support.helpTitle")}
              kind="glass"
              onPress={() => router.push("/(shop)/support")}
            />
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
          <GlassCard>
            <Txt variant="bodyLg">{t("shop.sellerMode")}</Txt>
          </GlassCard>
        </Press>
      ) : null}
      {me ? (
        <Press
          onPress={() => router.push("/(shop)/settings")}
          accessibilityLabel={t("mypage.profile.settings")}
        >
          <GlassCard>
            <Txt variant="bodyLg">{t("mypage.profile.settings")}</Txt>
          </GlassCard>
        </Press>
      ) : (
        <>
          <GuestSignupBand />
          <Button
            label={t("legal.title")}
            kind="glass"
            onPress={() => router.push("/(shop)/settings/legal")}
          />
        </>
      )}
      <Press onPress={() => setPicking(true)} accessibilityLabel={t("shop.language")}>
        <GlassCard>
          <Txt variant="caption" dim>
            {t("shop.language")}
          </Txt>
          <Txt variant="bodyLg">{t(`shop.localeName.${locale}`)}</Txt>
        </GlassCard>
      </Press>
      {picking ? (
        <Suspense fallback={null}>
          <LanguageSheet visible onClose={() => setPicking(false)} />
        </Suspense>
      ) : null}
    </Screen>
  );
}
