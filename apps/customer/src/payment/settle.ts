/** Order statuses that mean the payment has not settled yet. */
const PENDING_STATUSES: ReadonlySet<string> = new Set(["PENDING_PAYMENT", "CREATED"]);

export const SETTLE_ATTEMPTS = 15;
export const SETTLE_INTERVAL_MS = 1000;

export const isPendingStatus = (status: string): boolean => PENDING_STATUSES.has(status);

/** Polls fetchStatus until the order leaves a pending status or attempts run out. Returns the last status seen. */
export async function pollUntilSettled(
  fetchStatus: () => Promise<string>,
  sleep: (ms: number) => Promise<void> = (ms) => new Promise((resolve) => setTimeout(resolve, ms)),
  attempts: number = SETTLE_ATTEMPTS,
  intervalMs: number = SETTLE_INTERVAL_MS,
): Promise<string> {
  let status = await fetchStatus();
  for (let i = 1; isPendingStatus(status) && i < attempts; i++) {
    await sleep(intervalMs);
    status = await fetchStatus();
  }
  return status;
}
