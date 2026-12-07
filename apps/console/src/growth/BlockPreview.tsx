import type { BodyBlock } from "../api/cms";

/** Only https links and images render; anything else shows as plain text. Text is React-escaped, never innerHTML. */
const isSafeUrl = (url: string): boolean => /^https:\/\//i.test(url);

function renderBlock(block: BodyBlock, i: number) {
  switch (block.type) {
    case "heading":
      return <h3 key={i} className="text-lg font-semibold">{block.text}</h3>;
    case "paragraph":
      return <p key={i} className="text-white/90">{block.text}</p>;
    case "image":
      return isSafeUrl(block.src)
        ? <img key={i} src={block.src} alt={block.alt} className="w-full rounded-xl" loading="lazy" />
        : <p key={i} className="text-sm text-white/70">{block.alt}</p>;
    case "link":
      return isSafeUrl(block.href)
        ? <a key={i} href={block.href} rel="noopener noreferrer" className="text-teal underline">{block.label}</a>
        : <span key={i}>{block.label}</span>;
  }
}

export function BlockPreview({ blocks }: { blocks: BodyBlock[] }) {
  return <div className="flex flex-col gap-3">{blocks.map(renderBlock)}</div>;
}
