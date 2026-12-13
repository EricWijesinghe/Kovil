import { Button, GlassSheet, space } from "@kovil/ui";
import { useSyncExternalStore } from "react";
import { View } from "react-native";
import { WebView } from "react-native-webview";
import { useT } from "../i18n";
import { bridge } from "./getToken";

const WIDGET_HEIGHT = 320;

/** Native: shows the bridge page while a guarded call waits for a token. Mount once on screens that sign in. */
export function TurnstileHost() {
  const { t } = useT();
  const req = useSyncExternalStore(bridge.subscribe, bridge.get);
  if (!req) return null;
  const fromBridge = (url: string) => url === req.origin || url.startsWith(`${req.origin}/`);
  return (
    <GlassSheet visible onClose={() => req.fail("cancelled")}>
      <View style={{ height: WIDGET_HEIGHT }}>
        <WebView
          source={{ uri: req.url }}
          // Only the bridge page may speak; the widget's own frames load inside it.
          onMessage={(e) => { if (fromBridge(e.nativeEvent.url)) req.onMessage(e.nativeEvent.data); }}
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
        <Button kind="glass" label={t("shop.close")} onPress={() => req.fail("cancelled")} />
      </View>
    </GlassSheet>
  );
}
