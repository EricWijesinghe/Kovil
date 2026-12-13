import { space } from "@kovil/ui";
import { useSyncExternalStore } from "react";
import { View } from "react-native";
import { WebView } from "react-native-webview";
import { useT } from "../i18n";
import { AButton } from "../ui/Kit";
import { Sheet } from "../ui/Sheet";
import { bridge } from "./bridge";

const WIDGET_HEIGHT = 320;

/** Shows the Turnstile bridge page while sign-in waits for a token. Same hardening as the customer app. */
export function TurnstileHost() {
  const { t } = useT();
  const req = useSyncExternalStore(bridge.subscribe, bridge.get);
  if (!req) return null;
  const fromBridge = (url: string) => url === req.origin || url.startsWith(`${req.origin}/`);
  return (
    <Sheet visible title={t("auth.title")} onClose={() => req.fail("cancelled")}>
      <View style={{ height: WIDGET_HEIGHT }}>
        <WebView
          source={{ uri: req.url }}
          // No custom schemes (intent:, javascript:, file:); plain http only for a local dev bridge.
          originWhitelist={__DEV__ ? ["https://*", "http://*"] : ["https://*"]}
          // Only the bridge page may speak; the widget's own frames load inside it.
          onMessage={(e) => {
            if (fromBridge(e.nativeEvent.url)) req.onMessage(e.nativeEvent.data);
          }}
          onShouldStartLoadWithRequest={(r) => r.isTopFrame === false || fromBridge(r.url)}
          onError={() => req.fail("bridge_unavailable")}
          onHttpError={() => req.fail("bridge_unavailable")}
          incognito
          cacheEnabled={false}
          sharedCookiesEnabled={false}
          thirdPartyCookiesEnabled={false}
          setSupportMultipleWindows={false}
        />
      </View>
      <View style={{ paddingTop: space.sm }}>
        <AButton kind="o" label={t("c.close")} onPress={() => req.fail("cancelled")} />
      </View>
    </Sheet>
  );
}
