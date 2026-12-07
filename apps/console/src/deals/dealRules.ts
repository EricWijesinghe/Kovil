import type { AddDealItemRequest, CreateDealRequest } from "../api/deals";

const MAX_TITLE = 120;
const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export interface DealForm {
  title: string;
  startsAt: string;
  endsAt: string;
}

export interface DealItemForm {
  skuPublicId: string;
  dealPrice: string;
  stockCap: string;
  perUserLimit: string;
}

const isPositiveInt = (s: string) => /^\d+$/.test(s.trim()) && Number(s) > 0;

/** Field-level problem keys; empty when valid. The screen maps them to text. */
export function validateDealForm(f: DealForm, now: Date): string[] {
  const errors: string[] = [];
  if (f.title.trim() === "" || f.title.trim().length > MAX_TITLE) errors.push("title");
  const starts = Date.parse(f.startsAt);
  const ends = Date.parse(f.endsAt);
  if (Number.isNaN(starts) || Number.isNaN(ends) || ends <= starts) errors.push("window");
  else if (ends <= now.getTime()) errors.push("pastEnd");
  return errors;
}

/** Local datetime-local values become ISO instants so the server reads them in UTC. */
export function toDealRequest(f: DealForm): CreateDealRequest {
  return {
    title: f.title.trim(),
    startsAt: new Date(f.startsAt).toISOString(),
    endsAt: new Date(f.endsAt).toISOString(),
  };
}

/** Problem keys for an item; the deal price must sit below the SKU's regular price (checked server side). */
export function validateItemForm(f: DealItemForm): string[] {
  const errors: string[] = [];
  if (!UUID_PATTERN.test(f.skuPublicId.trim())) errors.push("sku");
  if (!isPositiveInt(f.dealPrice)) errors.push("dealPrice");
  if (!isPositiveInt(f.stockCap)) errors.push("stockCap");
  if (!isPositiveInt(f.perUserLimit)) errors.push("perUserLimit");
  return errors;
}

export function toItemRequest(f: DealItemForm): AddDealItemRequest {
  return {
    skuPublicId: f.skuPublicId.trim(),
    dealPriceKrw: Number(f.dealPrice),
    stockCap: Number(f.stockCap),
    perUserLimit: Number(f.perUserLimit),
  };
}
