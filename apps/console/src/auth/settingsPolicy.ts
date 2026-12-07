import type { SettingItem } from "../api/types";
import { canSeeSetting, type Role } from "./policy";

/** ADMIN never receives critical rows in the UI; the server also omits them (ADR-019). */
export const visibleSettings = (role: Role, settings: readonly SettingItem[]): SettingItem[] =>
  settings.filter((s) => canSeeSetting(role, s.critical));
