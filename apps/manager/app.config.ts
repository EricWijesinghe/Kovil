import type { ExpoConfig } from "expo/config";
import { COPYRIGHT_NOTICE } from "@kovil/config/copyright";

/**
 * KOVIL Manager (ADMIN and STAFF). Bundle id is a PLACEHOLDER until the KOVIL company store accounts
 * exist (see README "Store identifiers"); change it here and in the store consoles together, before the first build.
 */
const BUNDLE_ID = "com.kovilstyle.manager";

// A release build without the API URL fails the config load instead of shipping an app that cannot reach its API.
const RELEASE =
  process.env.EAS_BUILD_PROFILE?.startsWith("production") === true || process.env.KOVIL_RELEASE === "1";
if (RELEASE && !process.env.EXPO_PUBLIC_API_URL)
  throw new Error("EXPO_PUBLIC_API_URL is required in release builds");
// Staff bearer tokens and the refresh cookie must never cross plain HTTP in a shipped build.
for (const key of ["EXPO_PUBLIC_API_URL", "EXPO_PUBLIC_WEB_ORIGIN"] as const) {
  const value = process.env[key];
  if (RELEASE && value && !value.startsWith("https://"))
    throw new Error(`${key} must be https in release builds`);
}

// KOVIL-org Expo project and owner per environment (docs/store/eas-apps.md; mobile-release passes the Manager's
// project id as KOVIL_EAS_PROJECT_ID). Unset = no EAS project, OTA and push off, eas build refuses.
const EAS_PROJECT_ID = process.env.KOVIL_EAS_PROJECT_ID || undefined;
const EXPO_OWNER = process.env.KOVIL_EXPO_OWNER || undefined;

// Default brand assets: byte copies of the logo-board files in apps/customer/assets, pinned by logo-lock.
const BRAND = "./assets";

const config: ExpoConfig = {
  name: "KOVIL Manager",
  slug: "kovil-manager",
  ...(EXPO_OWNER ? { owner: EXPO_OWNER } : {}),
  scheme: "kovil-manager",
  version: "0.1.0",
  runtimeVersion: { policy: "fingerprint" },
  ...(EAS_PROJECT_ID ? { updates: { url: `https://u.expo.dev/${EAS_PROJECT_ID}` } } : {}),
  orientation: "portrait",
  userInterfaceStyle: "light",
  backgroundColor: "#FFFFFF",
  icon: `${BRAND}/icon.png`,
  ios: {
    bundleIdentifier: BUNDLE_ID,
    supportsTablet: true,
    infoPlist: {
      ITSAppUsesNonExemptEncryption: false,
      NSHumanReadableCopyright: COPYRIGHT_NOTICE,
    },
  },
  android: {
    package: BUNDLE_ID,
    // No adb/cloud backup of the staff session (cookie jar holds the refresh token).
    allowBackup: false,
    blockedPermissions: ["android.permission.RECORD_AUDIO", "android.permission.CAMERA"],
    // Logo board icon 1: black field (#111), pink kovil, white STYLE (same as apps/customer).
    adaptiveIcon: { foregroundImage: `${BRAND}/adaptive-icon.png`, backgroundColor: "#111111" },
  },
  plugins: [
    "expo-router",
    ["expo-notifications", { color: "#111111" }],
    ["expo-splash-screen", { image: `${BRAND}/splash.png`, imageWidth: 182, backgroundColor: "#111111" }],
  ],
  experiments: { typedRoutes: false },
  extra: { router: {}, ...(EAS_PROJECT_ID ? { eas: { projectId: EAS_PROJECT_ID } } : {}) },
};

export default config;
