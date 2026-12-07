export type FrameEventType = "impression" | "click" | "height";

export type FrameMessage = { type: FrameEventType; value?: number };

const EVENT_TYPES: ReadonlySet<string> = new Set<FrameEventType>(["impression", "click", "height"]);
export const MAX_FRAME_HEIGHT = 4000;

// ADR-035 bridge: allowlisted event types only; origin is checked by the caller.
export function parseFrameMessage(data: unknown): FrameMessage | null {
  if (typeof data !== "object" || data === null) return null;
  const { type, value } = data as { type?: unknown; value?: unknown };
  if (typeof type !== "string" || !EVENT_TYPES.has(type)) return null;
  if (type !== "height") return { type: type as FrameEventType };
  if (typeof value !== "number" || !Number.isFinite(value)) return null;
  return { type: "height", value: Math.min(Math.max(Math.round(value), 0), MAX_FRAME_HEIGHT) };
}
