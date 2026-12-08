// Integrations look: white surfaces, black primary, pink only for focus/selection.
const FOCUS = "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#FF4F9A]";

export const PRIMARY_BTN = `rounded-full bg-[#1D1D1F] px-4 py-2 text-sm font-semibold text-white disabled:opacity-40 ${FOCUS}`;
export const GHOST_BTN = `rounded-full border border-[rgba(60,60,67,0.16)] bg-white px-4 py-2 text-sm font-semibold text-[#1D1D1F] disabled:opacity-40 ${FOCUS}`;
export const DANGER_BTN = `rounded-full border border-danger bg-white px-4 py-2 text-sm font-semibold text-danger disabled:opacity-40 ${FOCUS}`;
export const INPUT = `w-full rounded-xl border border-[rgba(60,60,67,0.16)] bg-white px-3 py-2 text-[#1D1D1F] focus-visible:outline-2 focus-visible:outline-[#FF4F9A] selection:bg-[#FF4F9A]/20`;
export const CARD = "rounded-2xl bg-white p-5 shadow-sm";
