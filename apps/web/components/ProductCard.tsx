import Image from "next/image";
import Link from "next/link";
import type { Locale } from "@/lib/locales";
import type { ProductSummary } from "@/lib/api";
import { formatKrw } from "@/lib/price";

export function ProductCard({ product, locale }: { product: ProductSummary; locale: Locale }) {
  return (
    <li className="k-glass k-card">
      <Link href={`/${locale}/products/${encodeURIComponent(product.id)}`}>
        <Image src={product.thumbnailUrl} alt={product.title} width={480} height={600} sizes="(max-width: 640px) 50vw, 240px" />
        <span className="k-card-name">{product.title}</span>
      </Link>
      <span className="k-price">{formatKrw(product.priceKrw, locale)}</span>
    </li>
  );
}
