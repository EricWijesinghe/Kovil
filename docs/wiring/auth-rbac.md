# auth-rbac wiring (#30, #43)

- ES256 signing keys: `kovil.auth.jwt-jwk` (env `KOVIL_JWT_JWK`) or Secrets Manager via `jwt-jwk-secret-id`. Real secret and AWS apply are owner items.
- JWKS: `GET /.well-known/jwks.json` (JwksController). First key signs; all public keys verify. Tokens carry the signing `kid`.
- Kid rotation test: `TokenServiceTest.rotatedOutKeyVerifiesUntilDroppedFromSet`.
- Role guard: `RoleGuard` (ADR-012) checked in `RoleService.grant/revoke`. ArchUnit: `ArchitectureTest.roleServiceChecksRoleGuardBeforeWriting` (on main).
