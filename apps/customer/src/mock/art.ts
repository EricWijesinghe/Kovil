/** Original demo artwork: flat garment silhouettes as SVG data URIs. No photographs, no third-party art. */
export type Garment = "tee" | "shirt" | "hoodie" | "knit" | "coat" | "trousers" | "skirt" | "shorts";

export interface Palette {
  name: string;
  bg: string;
  ink: string;
  fabric: string;
  shade: string;
}

const SHAPES: Record<Garment, string> = {
  tee: "M120 96 L150 80 Q200 112 250 80 L280 96 L318 168 L288 186 L272 160 L272 388 Q200 402 128 388 L128 160 L112 186 L82 168 Z",
  shirt: "M118 92 L152 78 Q200 110 248 78 L282 92 L318 176 L290 192 L274 166 L274 404 Q200 418 126 404 L126 166 L110 192 L82 176 Z",
  hoodie: "M124 96 Q200 40 276 96 L292 108 L320 178 L292 192 L274 168 L274 396 Q200 410 126 396 L126 168 L108 192 L80 178 L108 108 Z",
  knit: "M120 100 L150 84 Q200 116 250 84 L280 100 L324 214 L296 226 L274 186 L278 412 Q200 428 122 412 L126 186 L104 226 L76 214 Z",
  coat: "M130 80 L162 66 L200 110 L238 66 L270 80 L304 170 L280 182 L272 150 L278 452 Q200 466 122 452 L128 150 L120 182 L96 170 Z",
  trousers: "M134 84 L266 84 L282 430 L224 430 L202 210 L178 430 L118 430 Z",
  skirt: "M146 110 L254 110 L316 410 Q200 440 84 410 Z",
  shorts: "M134 86 L266 86 L276 300 L210 300 L200 196 L190 300 L124 300 Z",
};

/** Seam and detail strokes drawn over the silhouette, in the shade colour. */
function details(g: Garment, p: Palette): string {
  const stroke = `fill="none" stroke="${p.shade}" stroke-width="4" stroke-opacity=".55" stroke-linecap="round"`;
  switch (g) {
    case "shirt":
    case "tee":
    case "knit":
      return `<path d="M152 84 Q200 124 248 84" ${stroke}/><path d="M200 124 V396" ${stroke} stroke-dasharray="2 12"/>`;
    case "hoodie":
      return `<path d="M164 104 Q200 140 236 104" ${stroke}/><path d="M200 140 V380" ${stroke} stroke-dasharray="2 12"/>`;
    case "coat":
      return `<path d="M200 112 L164 152 M200 112 L236 152" ${stroke}/><circle cx="200" cy="220" r="5" fill="${p.shade}"/><circle cx="200" cy="290" r="5" fill="${p.shade}"/><circle cx="200" cy="360" r="5" fill="${p.shade}"/>`;
    case "trousers":
    case "shorts":
      return `<path d="M200 200 V${g === "shorts" ? 290 : 420}" ${stroke}/><path d="M160 110 L150 260 M240 110 L250 260" ${stroke} stroke-width="2"/>`;
    case "skirt":
      return `<path d="M170 130 L140 390 M200 120 L200 420 M230 130 L260 390" ${stroke} stroke-width="2"/>`;
  }
}

function svg(g: Garment, p: Palette, close: boolean): string {
  // Close-up crops the centre of the garment for the second gallery image.
  const view = close ? ` transform="translate(200 210) scale(2.1) translate(-200 -230)"` : "";
  return [
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 500">`,
    `<defs>`,
    `<radialGradient id="bg" cx="50%" cy="28%" r="85%"><stop offset="0" stop-color="${p.bg}"/><stop offset="1" stop-color="${p.ink}"/></radialGradient>`,
    `<linearGradient id="fb" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="${p.shade}"/><stop offset=".3" stop-color="${p.fabric}"/><stop offset=".72" stop-color="${p.fabric}"/><stop offset="1" stop-color="${p.shade}"/></linearGradient>`,
    `<pattern id="wv" width="9" height="9" patternUnits="userSpaceOnUse" patternTransform="rotate(40)"><line x1="0" y1="0" x2="0" y2="9" stroke="${p.shade}" stroke-opacity=".16" stroke-width="2"/></pattern>`,
    `<filter id="sh" x="-30%" y="-30%" width="160%" height="160%"><feDropShadow dx="0" dy="12" stdDeviation="12" flood-opacity=".32"/></filter>`,
    `</defs>`,
    `<rect width="400" height="500" fill="url(#bg)"/>`,
    `<ellipse cx="200" cy="462" rx="132" ry="13" fill="#000" fill-opacity=".26"/>`,
    `<g${view}>`,
    `<path d="${SHAPES[g]}" fill="url(#fb)" filter="url(#sh)"/>`,
    `<path d="${SHAPES[g]}" fill="url(#wv)"/>`,
    `<path d="${SHAPES[g]}" fill="none" stroke="#fff" stroke-opacity=".28" stroke-width="2"/>`,
    details(g, p),
    `</g>`,
    `</svg>`,
  ].join("");
}

/** Gallery image as a data URI. Front view, or a close-up when `close` is set. */
export function garmentArt(g: Garment, p: Palette, close = false): string {
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg(g, p, close))}`;
}
