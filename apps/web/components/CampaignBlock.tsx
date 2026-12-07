import Image from "next/image";
import type { ServedBlock } from "@/lib/ads";

// Text and URLs come from the ad payload; React escapes the text and the CTA is an https link only.
export function CampaignBlock({ block }: { block: ServedBlock }) {
  return (
    <section className="k-glass k-panel">
      {block.imageUrl ? (
        <Image src={block.imageUrl} alt="" width={960} height={540} sizes="100vw" unoptimized />
      ) : null}
      <h2>{block.headline}</h2>
      <a href={block.ctaUrl} rel="sponsored noopener noreferrer" className="k-cta k-primary">
        {block.cta}
      </a>
    </section>
  );
}
