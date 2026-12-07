"use client";

import Image from "next/image";
import { useState } from "react";
import { productViewName } from "@/lib/viewTransition";

/** Product gallery: images stack in one grid cell and crossfade on thumbnail select (CSS, ADR-030 motion). */
export function ProductGallery({ images, alt, thumbLabel, productId }: { readonly images: readonly string[]; readonly alt: string; readonly thumbLabel: string; readonly productId: string }) {
  const [index, setIndex] = useState(0);
  return (
    <figure className="k-glass k-gallery">
      <div className="k-gallery-stage">
        {images.map((src, i) => (
          <Image
            key={src}
            src={src}
            alt={i === 0 ? alt : ""}
            width={960}
            height={1200}
            sizes="(max-width: 860px) 100vw, 560px"
            priority={i === 0}
            style={i === 0 ? { viewTransitionName: productViewName(productId) } : undefined}
            className={i === index ? "is-current" : undefined}
            aria-hidden={i !== index}
          />
        ))}
      </div>
      {images.length > 1 ? (
        <div className="k-gallery-thumbs" role="group" aria-label={thumbLabel}>
          {images.map((src, i) => (
            <button key={src} type="button" className="k-gallery-thumb" aria-pressed={i === index} aria-label={`${alt} ${i + 1}`} onClick={() => setIndex(i)}>
              <Image src={src} alt="" width={96} height={120} sizes="72px" />
            </button>
          ))}
        </div>
      ) : null}
    </figure>
  );
}
