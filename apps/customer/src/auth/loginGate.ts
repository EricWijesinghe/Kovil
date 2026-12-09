import type { Href } from "expo-router";

/** Sign-in route that brings the user back to `returnTo` after login (C-04). Pair with safeReturnTo on the receiving side. */
export function signInHref(returnTo?: string): Href {
  return returnTo ? { pathname: "/(auth)/sign-in", params: { returnTo } } : "/(auth)/sign-in";
}

/** Sign-up route that keeps the same return target as sign-in, so a guest who switches forms still lands back. */
export function signUpHref(returnTo?: string): Href {
  return returnTo ? { pathname: "/(auth)/sign-up", params: { returnTo } } : "/(auth)/sign-up";
}
