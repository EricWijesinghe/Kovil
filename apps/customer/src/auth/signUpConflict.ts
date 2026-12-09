/** Sign-in method that already owns an email at sign-up (C-10). Null for any other error. */
export type TakenMethod = "kakao" | "password";

export function takenMethod(code: string | undefined): TakenMethod | null {
  if (code === "EMAIL_TAKEN_KAKAO") return "kakao";
  if (code === "EMAIL_TAKEN") return "password";
  return null;
}
