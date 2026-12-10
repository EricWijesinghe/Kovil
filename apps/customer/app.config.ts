import { existsSync } from "node:fs";
import type { ExpoConfig } from "expo/config";
import { COPYRIGHT_NOTICE } from "@kovil/config/copyright";

// Bundle ids and scheme per ADR-044 (store release). Universal/App Links domain comes from env, never hardcoded.
const LINK_DOMAIN = process.env.KOVIL_LINK_DOMAIN ?? "";
const BUNDLE_ID = "com.kovilstyle.app";
/** Reversed iOS OAuth client id (com.googleusercontent.apps.<id>), empty until the iOS client exists. */
const GOOGLE_IOS_CLIENT_ID = process.env.GOOGLE_IOS_CLIENT_ID ?? "";
const GOOGLE_IOS_URL_SCHEME = GOOGLE_IOS_CLIENT_ID ? GOOGLE_IOS_CLIENT_ID.split(".").reverse().join(".") : "";

// Demo fixtures (EXPO_PUBLIC_DEMO=1) must never reach a store build: fail the config load instead.
if (process.env.EXPO_PUBLIC_DEMO === "1" && (process.env.EAS_BUILD_PROFILE === "production" || process.env.KOVIL_RELEASE === "1")) {
  throw new Error("EXPO_PUBLIC_DEMO=1 is not allowed in release builds");
}

// Local file only if it exists: CI reads this config before EAS injects the file env vars.
const googleFile = (envName: string, fallback: string): { googleServicesFile?: string } => {
  const file = process.env[envName] ?? (existsSync(fallback) ? fallback : undefined);
  return file ? { googleServicesFile: file } : {};
};

const config: ExpoConfig = {
  name: "KOVIL",
  slug: "kovil",
  scheme: "kovil",
  version: "0.1.0",
  // Fingerprint runtime: OTA updates only reach builds whose native layer matches (native change = new runtime, no OTA).
  runtimeVersion: { policy: "fingerprint" },
  // Set KOVIL_EAS_PROJECT_ID once `eas init` has run (repo variable EAS_PROJECT_ID in CI); unset keeps OTA disabled.
  ...(process.env.KOVIL_EAS_PROJECT_ID
    ? {
        updates: { url: `https://u.expo.dev/${process.env.KOVIL_EAS_PROJECT_ID}` },
      }
    : {}),
  orientation: "portrait",
  userInterfaceStyle: "light",
  backgroundColor: "#FFFFFF",
  icon: "./assets/icon.png",
  ios: {
    bundleIdentifier: BUNDLE_ID,
    ...googleFile("GOOGLE_SERVICE_INFO_PLIST", "./GoogleService-Info.plist"), // EAS file env in CI
    supportsTablet: true,
    // Sign in with Apple entitlement (App Store guideline 4.8 when Google or Kakao is offered).
    usesAppleSignIn: true,
    ...(LINK_DOMAIN ? { associatedDomains: [`applinks:${LINK_DOMAIN}`] } : {}),
    infoPlist: {
      ITSAppUsesNonExemptEncryption: false,
      NSHumanReadableCopyright: COPYRIGHT_NOTICE,
      // Google's iOS OAuth client redirects to its reversed client id scheme (set in CI from GOOGLE_IOS_CLIENT_ID).
      ...(GOOGLE_IOS_URL_SCHEME ? { CFBundleURLTypes: [{ CFBundleURLSchemes: [GOOGLE_IOS_URL_SCHEME] }] } : {}),
    },
  },
  android: {
    package: BUNDLE_ID,
    ...googleFile("GOOGLE_SERVICES_JSON", "./google-services.json"), // EAS file env in CI
    blockedPermissions: ["android.permission.RECORD_AUDIO"],
    adaptiveIcon: { foregroundImage: "./assets/adaptive-icon.png", backgroundColor: "#FFFFFF" },
    ...(LINK_DOMAIN
      ? { intentFilters: [{ action: "VIEW", autoVerify: true, data: [{ scheme: "https", host: LINK_DOMAIN }], category: ["BROWSABLE", "DEFAULT"] }] }
      : {}),
  },
  // Static output: one HTML per route, so each page loads only its own script tags (ADR-011 rev).
  web: { bundler: "metro", output: "static", favicon: "./assets/favicon.png" },
  plugins: [
    "expo-router",
    "expo-web-browser",
    "expo-apple-authentication",
    ["expo-splash-screen", { image: "./assets/splash.png", imageWidth: 220, backgroundColor: "#111111" }],
  ],
  // KOVIL_DEMO_BASE serves the demo export under a Pages sub-path (e.g. /Kovil/app); unset = root.
  experiments: { typedRoutes: false, ...(process.env.KOVIL_DEMO_BASE ? { baseUrl: process.env.KOVIL_DEMO_BASE } : {}) },
  extra: { router: {}, eas: { projectId: "5c3837a8-2cc1-419a-a29e-a57308350c69" } },
};

export default config;
