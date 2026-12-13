import { space, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { Switch, View } from "react-native";
import { sectionAllowed, type SectionKey } from "../../../src/auth/policy";
import { useMe, useSession } from "../../../src/auth/SessionProvider";
import { useT, type MessageKey } from "../../../src/i18n";
import { LOCALES } from "../../../src/i18n/translate";
import { usePush } from "../../../src/push/PushProvider";
import { AButton, Divider, Panel, Row, Tabs } from "../../../src/ui/Kit";
import { Screen } from "../../../src/ui/Screen";
import { ErrorBox } from "../../../src/ui/States";

const LINKS: { section: SectionKey; route: string; label: MessageKey }[] = [
  { section: "notices", route: "/notices", label: "sec.notices" },
  { section: "coupons", route: "/coupons", label: "sec.coupons" },
  { section: "points", route: "/points", label: "sec.points" },
];

export default function More() {
  const { t, locale, setLocale } = useT();
  const me = useMe();
  const { signOut } = useSession();
  const push = usePush();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<unknown>(null);
  const run = async (task: () => Promise<void>) => {
    setError(null);
    setBusy(true);
    try {
      await task();
    } catch (e: unknown) {
      setError(e);
    } finally {
      setBusy(false);
    }
  };
  // Unregister this device first, while the session can still authorize the call. A failed revoke is not fatal
  // (the token dies with the session server-side); a failed logout is shown and the session stays.
  const leave = () =>
    run(async () => {
      await push.setEnabled(false).catch(() => undefined);
      await signOut();
    });
  return (
    <Screen title={t("tab.more")} padded={false}>
      {LINKS.filter((l) => sectionAllowed(me.role, l.section)).map((l) => (
        <Row key={l.route} title={t(l.label)} onPress={() => router.push(l.route as never)} />
      ))}
      <View style={{ padding: space.lg, gap: space.md }}>
        <Panel>
          <Txt variant="title">{t("more.account")}</Txt>
          <Txt>{me.displayName}</Txt>
          <Txt variant="caption" dim>
            {t("more.role", { role: t(`role.${me.role}`) })}
          </Txt>
        </Panel>
        <Panel>
          <Txt variant="title">{t("more.language")}</Txt>
          <Tabs
            tabs={LOCALES.map((l) => ({ key: l, label: l === "ko" ? "한국어" : "English" }))}
            value={locale}
            onChange={setLocale}
          />
          <Divider />
          <View style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between" }}>
            <View style={{ flex: 1 }}>
              <Txt variant="bodyLg">{t("more.push")}</Txt>
              <Txt variant="caption" dim>
                {push.available
                  ? t(push.enabled ? "more.pushOn" : "more.pushOff")
                  : t("more.pushUnavailable")}
              </Txt>
            </View>
            <Switch
              accessibilityLabel={t("more.push")}
              disabled={!push.available}
              value={push.enabled}
              onValueChange={(on) => void run(() => push.setEnabled(on))}
            />
          </View>
        </Panel>
        <Txt variant="caption" dim>
          {t("sec.webOnly")}
        </Txt>
        {error ? <ErrorBox error={error} /> : null}
        <AButton
          testID="sign-out"
          kind="o"
          label={t("auth.signOut")}
          busy={busy}
          onPress={() => void leave()}
        />
      </View>
    </Screen>
  );
}
