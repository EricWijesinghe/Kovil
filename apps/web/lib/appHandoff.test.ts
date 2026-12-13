import { describe, expect, it } from "vitest";
import { appHandoffUrl, isLinkPreviewBot } from "./appHandoff";

const APP = "https://app.kovilstyle.com";
const PHONE = "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 Mobile/15E148 Safari/604.1";

describe("isLinkPreviewBot", () => {
  it.each([
    "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)",
    "Twitterbot/1.0",
    "Mozilla/5.0 (compatible; kakaotalk-scrap/1.0; +https://devtalk.kakao.com/)",
    "WhatsApp/2.23.20.0",
    "TelegramBot (like TwitterBot)",
    "Slackbot-LinkExpanding 1.0 (+https://api.slack.com/robots)",
    "Mozilla/5.0 (compatible; Googlebot/2.1; +http://www.google.com/bot.html)",
    "Mozilla/5.0 (compatible; Yeti/1.1; +https://naver.me/spd)",
    "Zalo",
    "Discordbot/2.0",
  ])("treats %s as a preview/crawler", (ua) => {
    expect(isLinkPreviewBot(ua)).toBe(true);
  });

  it("treats phone browsers and in-app webviews as people", () => {
    expect(isLinkPreviewBot(PHONE)).toBe(false);
    expect(isLinkPreviewBot(`${PHONE} KAKAOTALK 10.4.5`)).toBe(false);
    expect(isLinkPreviewBot(null)).toBe(false);
  });
});

describe("appHandoffUrl", () => {
  it("sends a shared product link to the same product in the app PWA, keeping ?ref", () => {
    expect(appHandoffUrl(APP, "/en/products/p-42", "?ref=ABCD2345&utm=x", PHONE)).toBe(
      "https://app.kovilstyle.com/product/p-42?ref=ABCD2345",
    );
  });

  it("keeps the id encoded and drops an empty query", () => {
    expect(appHandoffUrl(APP, "/vi/products/a%20b/", "", PHONE)).toBe("https://app.kovilstyle.com/product/a%20b");
  });

  it("leaves crawlers on the server-rendered page (OG preview, SEO)", () => {
    expect(appHandoffUrl(APP, "/en/products/p-42", "", "facebookexternalhit/1.1")).toBeNull();
  });

  it("only handles product detail paths with a valid locale", () => {
    expect(appHandoffUrl(APP, "/en/products", "", PHONE)).toBeNull();
    expect(appHandoffUrl(APP, "/en/products/p-42/opengraph-image", "", PHONE)).toBeNull();
    expect(appHandoffUrl(APP, "/xx/products/p-42", "", PHONE)).toBeNull();
    expect(appHandoffUrl(APP, "/en/blog/p-42", "", PHONE)).toBeNull();
  });

  it("lets people stay on the web page with ?view=web", () => {
    expect(appHandoffUrl(APP, "/en/products/p-42", "?view=web", PHONE)).toBeNull();
  });
});
