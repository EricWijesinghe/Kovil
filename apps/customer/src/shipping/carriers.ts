/** Korean carrier names, shown in small print under the English name (c-tracking). */
export const CARRIER_KO: Readonly<Record<string, string>> = {
  CJ_LOGISTICS: "CJ대한통운",
  HANJIN: "한진",
  LOTTE: "롯데",
  EPOST: "우체국",
  LOGEN: "로젠",
  KDEXP: "경동택배",
  DAESIN: "대신택배",
  ILYANG: "일양로지스",
};

type Translate = (key: string, args?: Record<string, string | number>) => string;

/** English carrier name through notify.tracking.carrier.<CODE>; an unknown code shows as-is. */
export function carrierName(code: string, t: Translate): string {
  const key = `notify.tracking.carrier.${code}`;
  const label = t(key);
  return label === key ? code : label;
}

/** Korean name for the small line; empty for an unknown code so no raw code shows twice. */
export const carrierKo = (code: string): string => CARRIER_KO[code] ?? "";
