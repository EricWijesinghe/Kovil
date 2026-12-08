/**
 * Original icon geometry on a 24 x 24 grid, drawn for a 1.8 px rounded stroke. Hand-drawn for Kovil;
 * not derived from SF Symbols or any licensed set. `fillable` icons get a solid variant by filling
 * their closed shapes; line-only icons thicken their stroke instead.
 */
export const ICON_GRID = 24;
export const ICON_STROKE = 1.8;

export const ICON_NAMES = [
  "home", "grid", "search", "heart", "bag", "user", "bell", "chat", "truck", "return",
  "shield-check", "tag", "flame", "sparkle", "size-ruler", "filter", "sort", "share", "camera", "star",
  "check", "close", "chevron", "plus", "minus", "gift", "globe", "sim-card", "ticket", "wallet", "settings",
  "tops",
  "bottoms",
  "outer",
  "dress",
  "shoes",
  "accessories",
  "food",
  "daily-goods",
  "points",
  "support",
  "orders",
  "seller",
] as const;

export type IconName = (typeof ICON_NAMES)[number];

export interface IconGeometry {
  readonly d: readonly string[];
  readonly fillable: boolean;
}

export const ICON_PATHS: Readonly<Record<IconName, IconGeometry>> = {
  home: { fillable: true, d: ["M3.5 10.2 12 3.5l8.5 6.7V19.5a1.5 1.5 0 0 1-1.5 1.5H15v-5.5a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1V21H5a1.5 1.5 0 0 1-1.5-1.5z"] },
  grid: { fillable: true, d: ["M4 4h6.5v6.5H4z", "M13.5 4H20v6.5h-6.5z", "M4 13.5h6.5V20H4z", "M13.5 13.5H20V20h-6.5z"] },
  search: { fillable: false, d: ["M17 10.5a6.5 6.5 0 1 1-13 0 6.5 6.5 0 0 1 13 0z", "M15.5 15.5 20 20"] },
  heart: { fillable: true, d: ["M12 20s-7.5-4.6-8.9-9.1C2.1 8 3.9 4.5 7.4 4.5c1.9 0 3.4 1 4.6 2.6 1.2-1.6 2.7-2.6 4.6-2.6 3.5 0 5.3 3.5 4.3 6.4C19.5 15.4 12 20 12 20z"] },
  bag: { fillable: true, d: ["M5 8h14l-1 12H6z", "M9 8V6.5a3 3 0 0 1 6 0V8"] },
  user: { fillable: true, d: ["M15.5 8a3.5 3.5 0 1 1-7 0 3.5 3.5 0 0 1 7 0z", "M4.5 20.5c.8-3.6 3.6-5.5 7.5-5.5s6.7 1.9 7.5 5.5z"] },
  bell: { fillable: true, d: ["M6 16v-5a6 6 0 0 1 12 0v5l1.5 2h-15z", "M10 20.5a2 2 0 0 0 4 0"] },
  chat: { fillable: true, d: ["M4 6a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H9l-4 3.5V16a2 2 0 0 1-1-2z"] },
  truck: { fillable: true, d: ["M2.5 6.5h11v9h-11z", "M13.5 10h4l3 3.2v2.3h-7", "M7.8 17.5a1.8 1.8 0 1 1-3.6 0 1.8 1.8 0 0 1 3.6 0z", "M19.8 17.5a1.8 1.8 0 1 1-3.6 0 1.8 1.8 0 0 1 3.6 0z"] },
  return: { fillable: false, d: ["M9 5 4.5 9.5 9 14", "M4.5 9.5H14a5.5 5.5 0 0 1 0 11h-4"] },
  "shield-check": { fillable: true, d: ["M12 3 4.5 5.8v5.7c0 4.6 3.1 8.3 7.5 9.5 4.4-1.2 7.5-4.9 7.5-9.5V5.8z", "M8.8 12.2l2.3 2.3 4.3-4.5"] },
  tag: { fillable: true, d: ["M3.5 12.2V4.5a1 1 0 0 1 1-1h7.7l8.3 8.3a1.5 1.5 0 0 1 0 2.1l-6.6 6.6a1.5 1.5 0 0 1-2.1 0z", "M8.5 7.5a1 1 0 1 1-2 0 1 1 0 0 1 2 0z"] },
  flame: { fillable: true, d: ["M12 3c.5 3.2 4.5 5.2 4.5 9.5A4.5 4.5 0 0 1 12 17a4.5 4.5 0 0 1-4.5-4.5c0-1.9.9-3.2 1.9-4.2.2 1.4.9 2.4 2 2.9C11 8.5 11.2 5.5 12 3z"] },
  sparkle: { fillable: true, d: ["M12 3c.6 4.6 2.4 6.4 7 7-4.6.6-6.4 2.4-7 7-.6-4.6-2.4-6.4-7-7 4.6-.6 6.4-2.4 7-7z", "M19 16.5c.2 1.2.6 1.6 1.8 1.8-1.2.2-1.6.6-1.8 1.8-.2-1.2-.6-1.6-1.8-1.8 1.2-.2 1.6-.6 1.8-1.8z"] },
  "size-ruler": { fillable: false, d: ["M3.5 16.5 16.5 3.5l4 4-13 13z", "M7 13l2 2", "M10 10l2 2", "M13 7l2 2"] },
  filter: { fillable: true, d: ["M4 5.5h16l-6.2 7.3v5.2l-3.6 1.8v-7z"] },
  sort: { fillable: false, d: ["M7 4v16", "M3.5 7.5 7 4l3.5 3.5", "M17 20V4", "M13.5 16.5 17 20l3.5-3.5"] },
  share: { fillable: false, d: ["M12 3.5v12", "M7.5 8 12 3.5 16.5 8", "M5 13v5.5a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V13"] },
  camera: { fillable: true, d: ["M4 8h3l1.8-2.5h6.4L17 8h3v11.5H4z", "M12 10.5a3.5 3.5 0 1 1 0 7 3.5 3.5 0 0 1 0-7z"] },
  star: { fillable: true, d: ["M12 3.5l2.6 5.3 5.9.9-4.2 4.1 1 5.8L12 16.9l-5.3 2.7 1-5.8-4.2-4.1 5.9-.9z"] },
  check: { fillable: false, d: ["M4.5 12.5l5 5L19.5 7"] },
  close: { fillable: false, d: ["M6 6l12 12", "M18 6 6 18"] },
  chevron: { fillable: false, d: ["M9 5.5 15.5 12 9 18.5"] },
  plus: { fillable: false, d: ["M12 5v14", "M5 12h14"] },
  minus: { fillable: false, d: ["M5 12h14"] },
  gift: { fillable: true, d: ["M4 9h16v4H4z", "M5 13v7.5h14V13", "M12 9v11.5", "M12 9c-1.5-3.5-5.5-4-5.5-1.5S9 9 12 9z", "M12 9c1.5-3.5 5.5-4 5.5-1.5S15 9 12 9z"] },
  globe: { fillable: false, d: ["M20.5 12a8.5 8.5 0 1 1-17 0 8.5 8.5 0 0 1 17 0z", "M3.5 12h17", "M12 3.5c2.5 2.5 3.5 5.2 3.5 8.5s-1 6-3.5 8.5c-2.5-2.5-3.5-5.2-3.5-8.5S9.5 6 12 3.5z"] },
  "sim-card": { fillable: true, d: ["M7 3h7.5L19 7.5V20a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z", "M9.5 12.5h5v5h-5z"] },
  ticket: { fillable: true, d: ["M3 7.5A1.5 1.5 0 0 1 4.5 6h15A1.5 1.5 0 0 1 21 7.5V10a2 2 0 0 0 0 4v2.5a1.5 1.5 0 0 1-1.5 1.5h-15A1.5 1.5 0 0 1 3 16.5V14a2 2 0 0 0 0-4z", "M14 6v12"] },
  wallet: { fillable: true, d: ["M4 7.5A1.5 1.5 0 0 1 5.5 6H18v3", "M3.5 9.5h17v10h-15a2 2 0 0 1-2-2z", "M16 14.5h2"] },
  "tops": { fillable: true, d: ["M8.5 3.5 4 6l-2 4 3 1.5V20h14v-8.5L22 10l-2-4-4.5-2.5a3.5 3.5 0 0 1-7 0z"] },
  "bottoms": { fillable: true, d: ["M5 3.5h14l.5 17h-6L12 11l-1.5 9.5h-6z", "M5 6.5h14"] },
  "outer": { fillable: true, d: ["M8 3.5 3.5 6v14h5V11h7v9h5V6L16 3.5a4 4 0 0 1-8 0z"] },
  "dress": { fillable: true, d: ["M9.5 3.5h5l.8 4.2L19 20.5H5L8.7 7.7z"] },
  "shoes": { fillable: true, d: ["M2.5 16.5V9.5h4.5l3 3.5 4-3 5.5 3.5v3.5z", "M2.5 18.5h19"] },
  "accessories": { fillable: false, d: ["M16 12a4 4 0 1 1-8 0 4 4 0 0 1 8 0z", "M9 8 8 3.5h8L15 8", "M9 16l-1 4.5h8L15 16"] },
  "food": { fillable: true, d: ["M3.5 11.5h17a8.5 8.5 0 0 1-17 0z", "M9 7.5c0-1.2 1-1.2 1-2.5", "M13 7.5c0-1.2 1-1.2 1-2.5"] },
  "daily-goods": { fillable: true, d: ["M3.5 9.5h17l-2 10h-13z", "M8 9.5 12 4l4 5.5"] },
  "points": { fillable: true, d: ["M12 4.5a7.5 7.5 0 1 1 0 15 7.5 7.5 0 0 1 0-15z", "M12 8v8", "M9.5 10.5h4a1.5 1.5 0 0 1 0 3h-4"] },
  "support": { fillable: false, d: ["M4.5 13v-2a7.5 7.5 0 0 1 15 0v2", "M4.5 12.5h2.5v5.5H4.5z", "M17 12.5h2.5v5.5H17z", "M19.5 18.5c0 2-2 2.5-5 2.5"] },
  "orders": { fillable: true, d: ["M6 3.5h12v17l-2-1.3-2 1.3-2-1.3-2 1.3-2-1.3-2 1.3z", "M9 8.5h6", "M9 12h6", "M9 15.5h4"] },
  "seller": { fillable: true, d: ["M3.5 9.5 5 4.5h14l1.5 5a2.5 2.5 0 0 1-5 0 2.5 2.5 0 0 1-5 0 2.5 2.5 0 0 1-5 0z", "M5.5 12.5V20h13v-7.5"] },
  settings: { fillable: false, d: ["M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z", "M10.5 3.5h3l.5 2.5 2 .9 2.2-1.4 2.1 2.1-1.4 2.2.9 2 2.5.5v3l-2.5.5-.9 2 1.4 2.2-2.1 2.1-2.2-1.4-2 .9-.5 2.5h-3l-.5-2.5-2-.9-2.2 1.4-2.1-2.1 1.4-2.2-.9-2-2.5-.5v-3l2.5-.5.9-2-1.4-2.2 2.1-2.1 2.2 1.4 2-.9z"] },
};
