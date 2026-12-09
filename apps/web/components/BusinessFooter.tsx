import Link from "next/link";
import { LEGAL_KINDS, legalLang, type LegalKind } from "@/content/legal";
import type { Locale } from "@/lib/locales";
import { businessInfo } from "@/lib/legal/business";
import { legalCopy, type LegalCopy } from "@/lib/legal/copy";
import { BusinessDetails } from "./BusinessDetails";
import { COPYRIGHT_NOTICE } from "@kovil/config/copyright";

const NAV_KEY = {
  terms: "navTerms",
  privacy: "navPrivacy",
  refund: "navRefund",
  youth: "navYouth",
  seller: "navSeller",
  business: "navBusiness",
} as const satisfies Record<LegalKind, keyof LegalCopy>;

/** Site footer: legal links, seller-of-record block and intermediary notice (ADR-033). */
export function BusinessFooter({ locale }: { locale: Locale }) {
  const copy = legalCopy(legalLang(locale));
  return (
    <footer className="k-glass k-footer">
      <nav aria-label={copy.footerTitle} className="k-footer-nav">
        {LEGAL_KINDS.map((kind) => (
          <Link key={kind} href={`/${locale}/legal/${kind}`} className="k-nav-link">
            {copy[NAV_KEY[kind]]}
          </Link>
        ))}
      </nav>
      <BusinessDetails info={businessInfo()} copy={copy} />
      <p className="k-footer-notice">{copy.intermediary}</p>
      <p className="k-footer-notice">{COPYRIGHT_NOTICE}</p>
    </footer>
  );
}
