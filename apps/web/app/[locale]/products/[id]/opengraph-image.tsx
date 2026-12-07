import { ImageResponse } from "next/og";
import { getProduct } from "@/lib/api";
import { formatKrw } from "@/lib/price";
import { localeOrNotFound } from "@/lib/route";
import { SITE_NAME } from "@/lib/site";

// Default Satori font has no Hangul or Arabic glyphs; bundle a font before launching non-Latin OG text.
// shortcut: default font only, add a locale font file when non-Latin product titles ship
export const alt = `${SITE_NAME} product`;
export const size = { width: 1200, height: 630 };
export const contentType = "image/png";
export const revalidate = 300;

type Props = { params: Promise<{ locale: string; id: string }> };

export default async function Image({ params }: Props) {
  const { locale: raw, id } = await params;
  const locale = localeOrNotFound(raw);
  const product = await getProduct(id);
  const title = product?.title ?? SITE_NAME;
  const price = product ? formatKrw(product.priceKrw, locale) : "";
  return new ImageResponse(
    (
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          justifyContent: "space-between",
          width: "100%",
          height: "100%",
          padding: 72,
          background: "linear-gradient(135deg, #f5f5f7 0%, #d8dde8 55%, #eef1f6 100%)",
          color: "#1d1d1f",
        }}
      >
        <div style={{ display: "flex", fontSize: 32, letterSpacing: 4 }}>{SITE_NAME}</div>
        <div style={{ display: "flex", flexDirection: "column", gap: 24 }}>
          <div style={{ display: "flex", fontSize: 72, fontWeight: 600, lineHeight: 1.1 }}>{title}</div>
          <div style={{ display: "flex", fontSize: 40 }}>{price}</div>
        </div>
      </div>
    ),
    size,
  );
}
