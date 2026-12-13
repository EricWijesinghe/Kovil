import type { SVGProps } from "react";

/** Stroke width for every line icon: 1.8px on the 24px grid (prototype spec). */
export const ICON_STROKE = 1.8;
const DEFAULT_ICON_SIZE = 18;

/** Path data per icon. Circles and rects are written as paths so each icon is a flat list of `d` strings. */
export const ICON_PATHS = {
  grid: ["M4 4h7v7H4z", "M13 4h7v7h-7z", "M4 13h7v7H4z", "M13 13h7v7h-7z"],
  tag: ["M4 4h8l8 8-8 8-8-8z", "M7.2 8.5a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0-2.6 0"],
  doc: ["M6 3h8l4 4v14H6z", "M14 3v4h4", "M9 12h6", "M9 16h6"],
  page: ["M4 5h16v14H4z", "M8 9h8", "M8 13h8"],
  flag: ["M5 21V4h11l-2 4 2 4H5"],
  store: ["M4 9l1.5-5h13L20 9", "M4 9a2.7 2.7 0 0 0 5.3 0 2.7 2.7 0 0 0 5.4 0 2.7 2.7 0 0 0 5.3 0", "M4 9h16v11H4z", "M10 20v-5h4v5"],
  user: ["M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8z", "M4 21c1-4 4-6 8-6s7 2 8 6"],
  users: ["M9 4.5a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0-7z", "M2.5 20c.8-3.5 3.3-5.5 6.5-5.5s5.7 2 6.5 5.5", "M16 4.5a3.5 3.5 0 0 1 0 7", "M18 14.5c2 .7 3.2 2.6 3.6 5.5"],
  box: ["M4 8l8-4 8 4v8l-8 4-8-4z", "M4 8l8 4 8-4", "M12 12v8"],
  refund: ["M4 12a8 8 0 1 0 2.5-5.8", "M4 4v4h4"],
  mega: ["M4 10v4h3l7 4V6l-7 4z", "M18 9a4 4 0 0 1 0 6"],
  bank: ["M3 9l9-5 9 5", "M5 10v7", "M9.5 10v7", "M14.5 10v7", "M19 10v7", "M3 20h18"],
  chart: ["M4 20V4", "M4 20h16", "M8 16v-5", "M12 16V8", "M16 16v-3"],
  filter: ["M4 6h16", "M7 12h10", "M10 18h4"],
  ticket: ["M4 7h16v3a2 2 0 0 0 0 4v3H4v-3a2 2 0 0 0 0-4z", "M14 7v10"],
  shield: ["M12 3L5 6v6c0 4.5 3 7.5 7 9 4-1.5 7-4.5 7-9V6z", "M9 12l2 2 4-4"],
  swap: ["M7 7h12l-3-3", "M17 17H5l3 3"],
  percent: ["M6 18L18 6", "M5 7a2 2 0 1 0 4 0a2 2 0 1 0-4 0z", "M15 17a2 2 0 1 0 4 0a2 2 0 1 0-4 0z"],
  chat: ["M4 5h16v11H9l-5 4z"],
  warn: ["M12 4L2.5 20h19z", "M12 10v4.5", "M12 17.5v.5"],
  mail: ["M3 5h18v14H3z", "M3 7l9 6 9-6"],
  ban: ["M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z", "M6 6l12 12"],
  image: ["M4 4h16v16H4z", "M9 9a1.6 1.6 0 1 0 0-.01", "M4 17l5-5 4 4 2-2 5 5"],
  search: ["M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14z", "M20 20l-4-4"],
  alert: ["M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z", "M12 7.5v5.5", "M12 16.5v.5"],
  settings: ["M4 7h9", "M17 7h3", "M4 17h3", "M11 17h9", "M13 5a2 2 0 1 0 0 4a2 2 0 1 0 0-4z", "M7 15a2 2 0 1 0 0 4a2 2 0 1 0 0-4z"],
  health: ["M3 12h4l2-5 4 10 2-5h6"],
  truck: ["M3 6h11v10H3z", "M14 9h4l3 3v4h-7", "M5.2 17.5a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0-3.6 0z", "M15.2 17.5a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0-3.6 0z"],
  ootd: ["M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z", "M8 12a4 4 0 1 0 8 0a4 4 0 1 0-8 0z"],
  bell: ["M6 16v-5a6 6 0 0 1 12 0v5l2 2H4z", "M10 20a2 2 0 0 0 4 0"],
  logout: ["M10 5H5v14h5", "M14 8l4 4-4 4", "M18 12H9"],
} as const satisfies Record<string, readonly string[]>;

export type IconName = keyof typeof ICON_PATHS;

export type IconProps = Omit<SVGProps<SVGSVGElement>, "name"> & { name: IconName; size?: number };

/** Decorative 1.8px line icon; the parent control carries the accessible label. */
export function Icon({ name, size = DEFAULT_ICON_SIZE, ...rest }: IconProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width={size}
      height={size}
      fill="none"
      stroke="currentColor"
      strokeWidth={ICON_STROKE}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
      {...rest}
    >
      {ICON_PATHS[name].map((d) => (
        <path key={d} d={d} />
      ))}
    </svg>
  );
}
