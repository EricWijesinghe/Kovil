import { notFound } from "next/navigation";
import { isLocale, type Locale } from "./locales";

export function localeOrNotFound(raw: string): Locale {
  if (!isLocale(raw)) notFound();
  return raw;
}
