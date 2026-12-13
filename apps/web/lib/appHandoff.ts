import { isLocale } from "./locales";

/**
 * Link-preview fetchers and search crawlers. They get the server-rendered product page (OG tags, JSON-LD);
 * people are handed to the app PWA, which has sign-up, cart and checkout (plan 2.15, C-01).
 * In-app browsers (KakaoTalk, Instagram, LINE webviews) are people, so only fetcher tokens are listed.
 */
const BOT_UA =
  /bot\b|bot\/|crawler|spider|facebookexternalhit|facebot|kakaotalk-scrap|whatsapp|slackbot|telegrambot|discordbot|linkedinbot|pinterest|embedly|iframely|skypeuripreview|vkshare|redditbot|applebot|yeti\/|daumoa|line-poker|zalo$|^zalo|viber|google-inspectiontool|lighthouse|headlesschrome/i;

const PRODUCT_PATH = /^\/([^/]+)\/products\/([^/]+)\/?$/;
const STAY_ON_WEB = "web";

export function isLinkPreviewBot(userAgent: string | null): boolean {
  return userAgent !== null && BOT_UA.test(userAgent);
}

/** App PWA URL for a shared product link, or null when this request should render the web page. */
export function appHandoffUrl(appUrl: string, pathname: string, search: string, userAgent: string | null): string | null {
  const match = PRODUCT_PATH.exec(pathname);
  if (!match || !isLocale(match[1] ?? "")) return null;
  const params = new URLSearchParams(search);
  if (params.get("view") === STAY_ON_WEB || isLinkPreviewBot(userAgent)) return null;
  const ref = params.get("ref");
  const query = ref ? `?${new URLSearchParams({ ref }).toString()}` : "";
  return `${appUrl}/product/${match[2]}${query}`;
}
