# Wiring: flags-perms (F10-04, /v1/me/permissions)

Integrator actions. This slice did not edit these shared files.

## Console (apps/console)
- Route: add `/flags` in `src/router.tsx` rendering `FlagsScreen` from `src/screens/Flags.tsx` (gate is `min="DEVELOPER"`).
- Nav: add a DEVELOPER-only entry labelled `flags.nav` linking to `/flags`.
- Permission gating: `hasPermission(perms, "flag:write")` from `src/api/flags.ts`; load perms with `createFlagsApi(api).myPermissions()`.
- i18n: keys are in `packages/i18n/locales/pending/flags-perms.{en,ko}.json` (namespace `flags`). Merge into locale files.

## Customer (apps/customer)
- `src/api/permissions.ts` exports `getMyPermissions(token)` and `hasPermission(perms, code)` for UI gating only.

## Backend
- `FeatureFlags` (public, `com.kovil.system.api`): `isEnabled(key, FlagSubject)`. Use `FlagSubject.anonymous(locale)` or `new FlagSubject(userId, roles, locale)`. Returns false on unknown flag or provider error (fail closed for callers that use default false).
- Kill switches seeded as `kill.payments`, `kill.payouts`, `kill.sms`, `kill.ads`, `kill.ai`, `kill.search_vendor` (enabled, killSwitch off). Guard: `if (!flags.isEnabled("kill.payments", subject)) block()`. Engaging a switch sets `killSwitch=true`, which makes `isEnabled` false. A missing kill row also blocks (fail closed), so seed before deploying a guard.
- Permissions `flag:read`, `flag:write` (DEVELOPER only) seeded in V44. Constants in `com.kovil.shared.security.Permissions`.
- Dependency `dev.openfeature:sdk:1.23.0` plus `compileOnly` `spotbugs-annotations:4.10.5` (needed for -Werror) added to `backend/gradle/libs.versions.toml` and `backend/kovil-app/build.gradle.kts`.
- Shared `SecurityConfig` unchanged: new routes fall under `anyRequest().authenticated()` plus `@PreAuthorize`.
- ArchitectureTest/ModulithTest: `system` module already exists; no MODULES change needed (not run here).

## OpenAPI
- Pending fragment: `docs/openapi-pending/flags-perms.yaml` (getMyPermissions, listFeatureFlags, saveFeatureFlag).
