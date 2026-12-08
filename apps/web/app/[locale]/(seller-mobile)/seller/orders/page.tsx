import { SellerOrders } from "@/components/seller-m/SellerOrders";
import { localeOrNotFound } from "@/lib/route";

type Props = { params: Promise<{ locale: string }> };

export default async function SellerOrdersPage({ params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  return <SellerOrders locale={locale} />;
}
