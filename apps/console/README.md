# console

Staff, admin and developer console: Vite + React 19 SPA, TanStack Router and Query, Tailwind, installable PWA (ADR-006, ADR-012).

- Env: `VITE_API_BASE_URL` (API origin), `VITE_ADS_ORIGIN` (separate origin that serves marketing HTML, ADR-035). Both validated at startup.
- Role gates in `src/auth/policy.ts` mirror server rules (UX only; the server decides).
- Marketing HTML only renders in `src/screens/PreviewFrame.tsx` (sandboxed, separate origin).
- Scripts: `pnpm dev`, `pnpm test`, `pnpm build`.
