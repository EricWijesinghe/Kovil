// ICU MessageFormat runtime (plural, select, number, date) shared by every app (ADR-029, T04-03).
// Plain {arg} placeholders remain valid ICU, so existing locale strings keep working.
import { IntlMessageFormat } from "intl-messageformat";

const compiled = new Map();

/** Formats an ICU message for a locale; compiled messages are cached per locale and text. */
export function formatIcu(locale, message, values = {}) {
  const key = `${locale}\u0000${message}`;
  let formatter = compiled.get(key);
  if (!formatter) {
    formatter = new IntlMessageFormat(message, locale);
    compiled.set(key, formatter);
  }
  return formatter.format(values);
}
