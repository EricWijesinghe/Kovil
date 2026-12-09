/** Auth screen link that carries `returnTo` so the guest lands back on their screen after login (C-04). */
export const authHref = (screen: "sign-in" | "sign-up", returnTo?: string): string =>
  returnTo ? `/(auth)/${screen}?returnTo=${encodeURIComponent(returnTo)}` : `/(auth)/${screen}`;

export const signInHref = (returnTo: string): string => authHref("sign-in", returnTo);
