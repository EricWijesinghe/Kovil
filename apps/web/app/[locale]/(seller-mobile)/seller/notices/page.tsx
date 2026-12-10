import { SellerNotices } from "@/components/seller-m/SellerNotices";
import { localeOrNotFound } from "@/lib/route";

type Props = { params: Promise<{ locale: string }> };

export default async function SellerNoticesPage({ params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  return <SellerNotices locale={locale} />;
}
