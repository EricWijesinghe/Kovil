const MS_PER_SECOND = 1000;
const SECONDS_PER_MINUTE = 60;
const SECONDS_PER_HOUR = 3600;

export interface Remaining {
  ended: boolean;
  hours: number;
  minutes: number;
  seconds: number;
}

/** Time left until {@code endsAtIso} at {@code nowMs}, floored to whole seconds and never negative. */
export function remaining(endsAtIso: string, nowMs: number): Remaining {
  const ms = Math.max(0, Date.parse(endsAtIso) - nowMs);
  const total = Math.floor(ms / MS_PER_SECOND);
  return {
    ended: ms === 0,
    hours: Math.floor(total / SECONDS_PER_HOUR),
    minutes: Math.floor((total % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE),
    seconds: total % SECONDS_PER_MINUTE,
  };
}

/** Milliseconds to add to the device clock so it matches the server clock. */
export function serverOffsetMs(serverTimeIso: string, deviceNowMs: number): number {
  return Date.parse(serverTimeIso) - deviceNowMs;
}
