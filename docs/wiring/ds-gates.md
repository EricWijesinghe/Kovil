# ds-gates wiring (M2)

- `apps/customer/src/i18n/resolve.ts` `translate()`: swap the `{arg}` regex for `formatIcu(locale, raw, args)` from `@kovil/i18n/src/icu.mjs` so plural and select work. Keep the en then ko then key fallback.
- `apps/console/src/index.css`: hand-written `--color-*` vars are checked by `packages/ui/scripts/check-tokens.mjs`. Replace them with generated `dist/tokens.css` import when the console wiring slice lands.
- `packages/api/src/schema.ts` is still the hand-written placeholder. Run `pnpm --filter @kovil/api gen` once deps are installed and commit the output, or the new CI drift step fails.
- RTL rule (`packages/config/eslint-logical-styles.mjs`) is applied to customer and console only. `apps/web` has no ESLint config or lint script, so it is not covered.
- Customer shell/_layout: none touched.
