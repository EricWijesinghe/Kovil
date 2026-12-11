import { SellerOrders } from "@/components/seller-m/SellerOrders";
import { parseOrderTab } from "@/lib/seller/mobile/orders";
import { localeOrNotFound } from "@/lib/route";

type Props = { params: Promise<{ locale: string }>; searchParams: Promise<{ tab?: string }> };

export default async function SellerOrdersPage({ params, searchParams }: Props) {
  const locale = localeOrNotFound((await params).locale);
  const { tab } = await searchParams;
  return <SellerOrders locale={locale} initialTab={parseOrderTab(tab)} />;
}
