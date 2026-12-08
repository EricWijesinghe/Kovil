import { SellerHome } from "@/components/seller-m/SellerHome";
import { localeOrNotFound } from "@/lib/route";

type Props = { params: Promise<{ locale: string }> };

export default async function SellerHomePage({ params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  return <SellerHome locale={locale} />;
}
