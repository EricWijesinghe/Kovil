import Link from "next/link";
import type { Locale } from "@/lib/locales";
import { t } from "@/lib/messages";

export function SiteHeader({ locale }: { locale: Locale }) {
  const link = (path: string, key: string) => (
    <Link href={`/${locale}${path}`} className="k-nav-link">
      {t(locale, key)}
    </Link>
  );
  return (
    <header className="k-glass k-header">
      <Link href={`/${locale}`} className="k-brand">
        KOVIL
      </Link>
      <nav aria-label="Primary" className="k-nav">
        {link("/categories/clothing", "w.nav.clothing")}
        {link("/sell", "w.nav.sell")}
        {link("/blog", "w.nav.blog")}
        {link("/news", "w.nav.news")}
      </nav>
    </header>
  );
}
