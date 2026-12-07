import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { findCampaign } from "@/content/campaigns";
import { creativeFrameSrc, serveCampaignLanding } from "@/lib/ads";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";
import { CampaignBlock } from "@/components/CampaignBlock";
import { CampaignFrame } from "@/components/CampaignFrame";

// Served creatives differ per request; the static creative below is the fallback.
export const dynamic = "force-dynamic";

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
  if (!campaign) notFound();
  const served = await serveCampaignLanding(locale);
  // Fail closed: with no served creative and no ads origin there is no sandbox host to load (ADR-035).
  const staticSrc = ADS_ORIGIN ? `${ADS_ORIGIN}/creatives/${campaign.creativeId}/v${campaign.creativeVersion}` : null;
  if (!served && !staticSrc) notFound();
  const framedSrc = served?.kind === "HTML" ? creativeFrameSrc(ADS_ORIGIN, served.serveId) : null;
  const frameTitle = t(locale, "w.campaign.frameTitle", { title: campaign.title });
  return (
    <article>
      <h1>{campaign.title}</h1>
      <p className="k-glass k-panel">{t(locale, "w.campaign.sponsored")}</p>
      {served?.kind === "HTML" && framedSrc && (
        <CampaignFrame src={framedSrc} title={frameTitle} height={campaign.frameHeight} />
      )}
      {served?.kind === "BLOCK" && <CampaignBlock block={served} />}
      {!served && staticSrc && <CampaignFrame src={staticSrc} title={frameTitle} height={campaign.frameHeight} />}
    </article>
  );
}
