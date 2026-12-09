export const DISCRETIONARY_REASON_MAX = 500;

/** Whole won amount, digits only, greater than zero. Null when the input is not a valid amount. */
export const parseRefundAmount = (raw: string): number | null => {
  const trimmed = raw.trim();
  if (!/^\d{1,12}$/.test(trimmed)) return null;
  const value = Number(trimmed);
  return value > 0 ? value : null;
};

export interface DiscretionaryDraftErrors {
  amount: boolean;
  reason: boolean;
}

/** Client-side check mirroring the server (amount > 0, reason 1-500 chars). The server stays the authority. */
export const validateDiscretionary = (amountRaw: string, reason: string): DiscretionaryDraftErrors => {
  const text = reason.trim();
  return {
    amount: parseRefundAmount(amountRaw) === null,
    reason: text.length === 0 || text.length > DISCRETIONARY_REASON_MAX,
  };
};

export const isDiscretionaryValid = (errors: DiscretionaryDraftErrors): boolean => !errors.amount && !errors.reason;
