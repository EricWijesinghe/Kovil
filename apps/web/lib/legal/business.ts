// Seller-of-record facts for KOVIL as the platform operator (E-Commerce Act art. 20, ADR-033).
// Values come from env at build/runtime; unset values render a visible TBD marker, never a fake number.
export type BusinessInfo = {
  name: string;
  representative: string;
  registrationNo: string;
  mailOrderNo: string;
  address: string;
  csPhone: string;
  csEmail: string;
  hosting: string;
};

export const TBD = "[TBD]";

const ENV_KEYS: Record<keyof BusinessInfo, string> = {
  name: "KOVIL_BIZ_NAME",
  representative: "KOVIL_BIZ_REPRESENTATIVE",
  registrationNo: "KOVIL_BIZ_REG_NO",
  mailOrderNo: "KOVIL_BIZ_MAIL_ORDER_NO",
  address: "KOVIL_BIZ_ADDRESS",
  csPhone: "KOVIL_BIZ_CS_PHONE",
  csEmail: "KOVIL_BIZ_CS_EMAIL",
  hosting: "KOVIL_BIZ_HOSTING",
};

/** Pure: maps env onto BusinessInfo; blank or missing keys become TBD. */
export function readBusinessInfo(env: Record<string, string | undefined>): BusinessInfo {
  const entries = (Object.keys(ENV_KEYS) as (keyof BusinessInfo)[]).map((field) => {
    const raw = env[ENV_KEYS[field]]?.trim();
    return [field, raw ? raw : TBD] as const;
  });
  return Object.fromEntries(entries) as BusinessInfo;
}

export const businessInfo = (): BusinessInfo => readBusinessInfo(process.env);
