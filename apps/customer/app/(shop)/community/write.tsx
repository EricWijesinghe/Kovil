import { LargeTitle, Screen, useScrollOffset } from "@kovil/ui";
import { useLocalSearchParams, useRouter } from "expo-router";
import { useEffect } from "react";
import { WritePost } from "../../../src/community/WritePost";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { signInHref } from "../../../src/auth/signInHref";

/** Write an OOTD post. Guests are sent to sign-in. */
export default function WriteRoute() {
  const { t } = useT();
  const router = useRouter();
  const { token } = useSession();
  const { productId } = useLocalSearchParams<{ productId?: string }>();
  const { scrollY, onScroll } = useScrollOffset();
  useEffect(() => {
    if (!token) router.replace(signInHref("/(shop)/community/write"));
  }, [token, router]);
  return (
    <Screen onScroll={onScroll}>
      <LargeTitle scrollY={scrollY}>{t("community.tab")}</LargeTitle>
      {token ? <WritePost kind="OOTD" token={token} initialTags={productId ? [productId] : []} /> : null}
    </Screen>
  );
}
