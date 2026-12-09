# Copyright notice wiring

Every app shows `COPYRIGHT_NOTICE` from `@kovil/config/copyright` (`packages/config/copyright.ts`):

- apps/customer: legal settings screen caption; iOS `NSHumanReadableCopyright` in `app.config.ts`.
- apps/console: login footer and sidebar caption; `index.html` author/copyright meta.
- apps/web: site footer (`BusinessFooter`); `authors` and `copyright` metadata in `app/[locale]/layout.tsx`.
- apps/seller: not on main yet. When it lands it must use `COPYRIGHT_NOTICE` in its sidebar bottom and login screen.
