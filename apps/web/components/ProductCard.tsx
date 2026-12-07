import Image from "next/image";
import { ViewTransitionLink } from "@/components/ViewTransitionLink";
import type { Locale } from "@/lib/locales";
import type { ProductSummary } from "@/lib/api";
import { formatKrw } from "@/lib/price";
import { productViewName } from "@/lib/viewTransition";

export function ProductCard({ product, locale, priority = false }: { product: ProductSummary; locale: Locale; priority?: boolean }) {
  const was = product.compareAtKrw;
  return (
    <li className="k-glass k-card">
      <ViewTransitionLink href={`/${locale}/products/${encodeURIComponent(product.id)}`} className="k-card-link">
        <span className="k-card-media">
          <Image
            src={product.thumbnailUrl}
            alt={product.title}
            width={480}
            height={600}
            sizes="(max-width: 640px) 62vw, 260px"
            priority={priority}
            style={{ viewTransitionName: productViewName(product.id) }}
          />
        </span>
        <span className="k-card-brand">{product.brand}</span>
        <span className="k-card-name">{product.title}</span>
      </ViewTransitionLink>
      <span className="k-price-row">
        <span className="k-price">{formatKrw(product.priceKrw, locale)}</span>
        {was !== undefined && was > product.priceKrw ? <s className="k-was">{formatKrw(was, locale)}</s> : null}
      </span>
    </li>
  );
}
