export const RESEND_SECONDS = 60;

/** Seconds to m:ss, e.g. 59 -> "0:59". */
export const formatCountdown = (seconds: number): string =>
  `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")}`;
