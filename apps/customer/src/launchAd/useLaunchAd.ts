import { useEffect, useRef, useState } from "react";
import { Platform } from "react-native";
import { usePathname } from "expo-router";
import { API_BASE_URL } from "../api/config";
import { useT } from "../i18n";
import { fetchLaunchAd } from "./launchAdApi";
import { isCheckoutRoute, isHiddenToday, type LaunchResponse } from "./launchAdLogic";
import { launchIdentity, readHiddenKey } from "./launchAdStore";

const APP_VERSION = "1.0.0"; // shortcut: hardcoded until expo-constants is wired; the server min-version check reads this value.

/** Cold start only: one fetch per app run, after first paint, never on checkout routes. */
export function useLaunchAd(): LaunchResponse | null {
  const { locale } = useT();
  const pathname = usePathname();
  const [ad, setAd] = useState<LaunchResponse | null>(null);
  const asked = useRef(false);

  useEffect(() => {
    if (asked.current || !API_BASE_URL || isCheckoutRoute(pathname)) return;
    asked.current = true;
    const now = new Date();
    if (isHiddenToday(readHiddenKey(), now)) return;
    const { deviceId, installedAt } = launchIdentity(now);
    const platform = Platform.OS === "ios" ? "IOS" : Platform.OS === "android" ? "ANDROID" : "WEB";
    void fetchLaunchAd({ locale, platform, appVersion: APP_VERSION, deviceId, installedAt }).then(setAd);
  }, [locale, pathname]);

  return ad;
}

