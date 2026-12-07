/** Parses the Toss success redirect query. Amount must be a positive integer KRW; anything else is rejected at the boundary. */
export interface ConfirmQuery {
  paymentKey: string;
  orderId: string;
  amount: number;
}

export function parseConfirmQuery(params: Record<string, string | string[] | undefined>): ConfirmQuery | null {
  const paymentKey = first(params.paymentKey);
  const orderId = first(params.orderId);
  const amountRaw = first(params.amount);
  if (!paymentKey || paymentKey.length > 200 || !orderId) return null;
  if (!amountRaw || !/^[1-9][0-9]{0,11}$/.test(amountRaw)) return null;
  return { paymentKey, orderId, amount: Number(amountRaw) };
}

const first = (v: string | string[] | undefined): string | undefined => (Array.isArray(v) ? v[0] : v);
