# s7 security capabilities: wiring

Backend pieces owned by this slice and where the other slices must call them.

| Piece | Location | Consumer to wire (not in s7 scope) |
|---|---|---|
| `GET /v1/me/capabilities` | `system/api/CapabilityController` | console `useCapabilities()` in packages/config |
| `CapabilityMatrix.ROWS` | `rbac/CapabilityMatrix` | s1 registry replaces hand-listed keys |
| `StepUpGate.enforce(actor, row, old, new, token)` | `security/StepUpGate` | `SettingsService.update` and `ChangeRequestService` call before write; map `stepup_required` to the console prompt |
| `LockoutGuard.checkAllowlist` / `checkMfaRaise` | `security/LockoutGuard` | settings save path, before validate-commit |
| `SecuritySettings` typed reads | `security/SecuritySettings` | session idle/max (auth session filter), `rateLimitAuthPerMin` / `rateLimitApiPerMin` (shared/ratelimit), `passwordMinLen` (password validation), `mfaRequiredAdmin` (staff login) |
| `SecuritySettings.consolePermits(ip)` | `security/SecuritySettings` | console request filter, using `ClientInfo.ip` |

Notes:
- Step-up token is the existing `StepUpVerifier` token (5 min TTL, one use). A critical write spends one token. Window semantics beyond that are not implemented.
- `stepup_required` is 403 per spec. Existing `CriticalGuard` still answers 412 `STEP_UP_REQUIRED`; reconcile when SettingsService is rewired.
- SecuritySettings reads through a 30 s cache with no write invalidation. Env seed resolution is not implemented here.
- Lockout guard does not know the caller's factors; the caller passes `callerHasTotp`.
