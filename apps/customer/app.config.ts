import { existsSync } from "node:fs";
import type { ExpoConfig } from "expo/config";
import { COPYRIGHT_NOTICE } from "@kovil/config/copyright";

// Bundle ids and scheme per ADR-044 (store release). Universal/App Links domain comes from env, never hardcoded.
const LINK_DOMAIN = process.env.KOVIL_LINK_DOMAIN ?? "";
const BUNDLE_ID = "com.kovilstyle.app";
/** Reversed iOS OAuth client id (com.googleusercontent.apps.<id>), empty until the iOS client exists. */
const GOOGLE_IOS_CLIENT_ID = process.env.GOOGLE_IOS_CLIENT_ID ?? "";
const GOOGLE_IOS_URL_SCHEME = GOOGLE_IOS_CLIENT_ID ? GOOGLE_IOS_CLIENT_ID.split(".").reverse().join(".") : "";

// A release build without the API URL fails the config load instead of shipping an app that cannot reach its API.
const RELEASE = process.env.EAS_BUILD_PROFILE?.startsWith("production") === true || process.env.KOVIL_RELEASE === "1";
if (RELEASE && !process.env.EXPO_PUBLIC_API_URL) throw new Error("EXPO_PUBLIC_API_URL is required in release builds");

// Local file only if it exists: CI reads this config before EAS injects the file env vars.
const googleFile = (envName: string, fallback: string): { googleServicesFile?: string } => {
  const file = process.env[envName] ?? (existsSync(fallback) ? fallback : undefined);
  return file ? { googleServicesFile: file } : {};
};

// Expo account: KOVIL's organization only (never a personal or DODA-era project). Both come from the environment
// (repo vars KOVIL_EAS_PROJECT_ID / KOVIL_EXPO_OWNER in CI); unset = no EAS project, OTA off, eas build refuses.
const EAS_PROJECT_ID = process.env.KOVIL_EAS_PROJECT_ID || undefined;
const EXPO_OWNER = process.env.KOVIL_EXPO_OWNER || undefined;

const config: ExpoConfig = {
  name: "KOVIL",
  ...(EXPO_OWNER ? { owner: EXPO_OWNER } : {}),
  slug: "kovil",
  scheme: "kovil",
  version: "0.1.0",
  // Fingerprint runtime: OTA updates only reach builds whose native layer matches (native change = new runtime, no OTA).
  runtimeVersion: { policy: "fingerprint" },
  // OTA only with the KOVIL org EAS project (KOVIL_EAS_PROJECT_ID); unset keeps OTA disabled.
  ...(EAS_PROJECT_ID ? { updates: { url: `https://u.expo.dev/${EAS_PROJECT_ID}` } } : {}),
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
    // Logo board icon 1: black field (#111), pink kovil, white STYLE (브랜드/로고_시안.html).
    adaptiveIcon: { foregroundImage: "./assets/adaptive-icon.png", backgroundColor: "#111111" },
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
    // Library-only picker (chat, claims, reviews, posts): iOS needs the purpose string; no camera or microphone.
    [
      "expo-image-picker",
      {
        photosPermission: "Attach photos to chats, claims, reviews and posts.",
        cameraPermission: false,
        microphonePermission: false,
      },
    ],
    // Splash = the icon composition on #111; 182 dp puts kovil at 52 px like the prototype splash (.logo.big).
    ["expo-splash-screen", { image: "./assets/splash.png", imageWidth: 182, backgroundColor: "#111111" }],
  ],
  experiments: { typedRoutes: false },
  extra: { router: {}, ...(EAS_PROJECT_ID ? { eas: { projectId: EAS_PROJECT_ID } } : {}) },
};

export default config;
