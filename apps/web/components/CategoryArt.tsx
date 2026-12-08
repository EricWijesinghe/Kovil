// Glossy blue category tile art, ported from customer CategoryIllustration (react-native-svg) to plain SVG.
// Glyph paths mirror packages/ui/src/icons/paths.ts (tops, bottoms, outer).
export type CategoryGlyph = "tops" | "bottoms" | "outer";

const GLYPHS: Record<CategoryGlyph, string[]> = {
  tops: ["M8.5 3.5 4 6l-2 4 3 1.5V20h14v-8.5L22 10l-2-4-4.5-2.5a3.5 3.5 0 0 1-7 0z"],
  bottoms: ["M5 3.5h14l.5 17h-6L12 11l-1.5 9.5h-6z", "M5 6.5h14"],
  outer: ["M8 3.5 3.5 6v14h5V11h7v9h5V6L16 3.5a4 4 0 0 1-8 0z"],
};

const SPARKLE = "M0,-7 L1.8,-1.8 L7,0 L1.8,1.8 L0,7 L-1.8,1.8 L-7,0 L-1.8,-1.8 Z";

/** Decorative: the tile link carries the accessible name. */
export function CategoryArt({ id, glyph }: { id: string; glyph: CategoryGlyph }) {
  const body = `cat-${id}-body`;
  const shine = `cat-${id}-shine`;
  return (
    <svg className="k-tile-art" viewBox="0 0 56 56" width="56" height="56" aria-hidden="true" focusable="false">
      <defs>
        <linearGradient id={body} x1="0" y1="0" x2="0.3" y2="1">
          <stop offset="0" stopColor="#7CB8FF" />
          <stop offset="0.45" stopColor="#2F6FEB" />
          <stop offset="1" stopColor="#1E4FC4" />
        </linearGradient>
        <linearGradient id={shine} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#FFFFFF" stopOpacity="0.85" />
          <stop offset="1" stopColor="#FFFFFF" stopOpacity="0" />
        </linearGradient>
      </defs>
      <ellipse cx="28" cy="50" rx="18" ry="3.5" fill="#2563EB" fillOpacity="0.18" />
      <rect x="4" y="3" width="48" height="48" rx="16" fill={`url(#${body})`} />
      <ellipse cx="22" cy="14" rx="15" ry="8" fill={`url(#${shine})`} />
      <path transform="translate(40 12)" d={SPARKLE} fill="#FACC15" />
      {/* Glyphs are authored on a 24-unit grid; offset to centre in the 56-unit tile. */}
      <g transform="translate(16 16)" fill="none" stroke="#FFFFFF" strokeWidth="1.6" strokeLinejoin="round">
        {GLYPHS[glyph].map((d) => (
          <path key={d} d={d} />
        ))}
      </g>
    </svg>
  );
}
