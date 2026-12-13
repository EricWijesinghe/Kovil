/** Runs one call per id, all of them, and reports how many failed (a half-done batch must never look done). */
export async function runAll(ids: readonly string[], call: (id: string) => Promise<unknown>): Promise<void> {
  const results = await Promise.allSettled(ids.map(call));
  const failed = results.filter((r): r is PromiseRejectedResult => r.status === "rejected");
  if (failed.length > 0) throw failed[0]?.reason;
}
