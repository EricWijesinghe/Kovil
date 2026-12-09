/** Customer-center contact from build-time env. A missing value hides its row. */
export interface CustomerCenterContact {
  email?: string;
  phone?: string;
}

export function customerCenterContact(raw: {
  email: string | undefined;
  phone: string | undefined;
}): CustomerCenterContact {
  const email = raw.email?.trim();
  const phone = raw.phone?.trim();
  return {
    ...(email ? { email } : {}),
    ...(phone ? { phone } : {}),
  };
}
