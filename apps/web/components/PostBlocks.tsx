import Image from "next/image";
import type { Block } from "@/content/posts";

export function PostBlocks({ blocks }: { blocks: Block[] }) {
  return (
    <>
      {blocks.map((block, i) => {
        switch (block.type) {
          case "heading":
            return <h2 key={i}>{block.text}</h2>;
          case "paragraph":
            return <p key={i}>{block.text}</p>;
          case "image":
            return <Image key={i} src={block.src} alt={block.alt} width={960} height={540} sizes="100vw" unoptimized />;
        }
      })}
    </>
  );
}
