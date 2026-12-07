import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { findCampaign } from "@/content/campaigns";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";
import { CampaignFrame } from "@/components/CampaignFrame";

export const dynamic = "force-static";

type Props = { params: Promise<{ locale: string; slug: string }> };

const ADS_ORIGIN = process.env.NEXT_PUBLIC_ADS_ORIGIN ?? "";

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { locale: raw, slug } = await params;
  const locale = localeOrNotFound(raw);
  const campaign = findCampaign(slug);
  if (!campaign) return {};
  return pageMetadata({ locale, path: `/campaigns/${slug}`, title: campaign.title, description: campaign.title });
}

export default async function CampaignPage({ params }: Props) {
  const { locale: raw, slug } = await params;
  const locale = localeOrNotFound(raw);
  const campaign = findCampaign(slug);
  // Fail closed: without the ads origin there is no sandbox host to load (ADR-035).
  if (!campaign || !ADS_ORIGIN) notFound();
  const src = `${ADS_ORIGIN}/creatives/${campaign.creativeId}/v${campaign.creativeVersion}`;
  return (
    <article>
      <h1>{campaign.title}</h1>
      <p className="k-glass k-panel">{t(locale, "w.campaign.sponsored")}</p>
      <CampaignFrame
        src={src}
        title={t(locale, "w.campaign.frameTitle", { title: campaign.title })}
        height={campaign.frameHeight}
      />
    </article>
  );
}
