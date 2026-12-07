import { ApiError } from "./client";
import { t } from "../i18n/useT";

/** Maps stable problem codes to copy; never shows raw server detail to staff. */
export function errorMessage(e: unknown): string {
  if (!(e instanceof ApiError)) return t("c.errorGeneric");
  if (e.code === "STEP_UP_REQUIRED") return t("cn.stepUpRequired");
  if (e.status === 403) return t("cn.forbidden");
  return t("c.errorGeneric");
}
