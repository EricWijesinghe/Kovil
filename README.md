# kovil STYLE

Clothing marketplace for foreign residents and newcomers in Korea. Multi-vendor, with one storefront, a seller center and an admin console.

[![Java 21](https://img.shields.io/badge/Java-21-111111)](docs/04-platform.md)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-111111)](docs/04-platform.md)
[![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-111111)](docs/04-platform.md)
[![Expo SDK 58](https://img.shields.io/badge/Expo-SDK%2058-111111)](docs/04-platform.md)
[![License](https://img.shields.io/badge/license-all%20rights%20reserved-lightgrey)](LICENSE)

**Status:** Phase 0 (foundation) in progress. See [`docs/PROGRESS.md`](docs/PROGRESS.md).

## What is in the MVP

- **Customer app** (phone and PWA, English by default): browse, product detail, cart, checkout, orders, refunds and claims, chat, community and points.
- **Seller center** (responsive): today's tasks, orders and shipping, invoices, buyer chat and claims.
- **Admin console** (desktop): review queue, seller management, fees, coupons, refunds, community and member roles.
- **Ads and payments**: placements and settlement, ledger-backed money movement. Payment providers stay dormant until configured.
- **Languages**: English (default), Korean, Nepali, Hindi, Sinhala, Vietnamese, Chinese, Uzbek, Russian, Mongolian, Thai, Indonesian, Filipino, Burmese, Khmer, Bengali, Urdu, Kazakh, Kyrgyz, Japanese and Arabic.

Design system: [`docs/design/company/`](docs/design/company/) (MVP scope, screens, user stories, flows) and [ADR-030](docs/00-decisions.md) (tokens, colour roles, motion, glass).

## Design

- White page, black ink and primary buttons, Kovil Pink for discounts, coupons, selection, NEW and pay.
- Flat grey surfaces and small radii. Frosted glass only on chrome (header, tab bar, sheets, sticky buy bar).
- Line icons at 1.8 px. No emoji in any interface.
- Tokens live in [`packages/ui/tokens.json`](packages/ui/tokens.json) and are gated for WCAG 2.2 AA contrast.

## Live demo

Demo data only. No backend and no payments. Built from `main` by [`pages-demo.yml`](.github/workflows/pages-demo.yml).

- [Landing page](https://ericwijesinghe.github.io/Kovil/)
- [Customer app](https://ericwijesinghe.github.io/Kovil/app/)
- [Admin console](https://ericwijesinghe.github.io/Kovil/console/)

## Architecture

A Spring Boot modular monolith (Spring Modulith, PostgreSQL 17) behind a contract-first OpenAPI, with Expo, Vite and Next.js front ends in one pnpm and Turborepo monorepo. Details: [`docs/03-architecture.md`](docs/03-architecture.md).

## Quickstart

Prerequisites: JDK 21, Node 22 LTS with pnpm 10, Docker with Compose v2.

```bash
docker compose -f compose/compose.yaml up -d        # PostgreSQL, MinIO, Valkey, ElasticMQ, Mailpit, WireMock
(cd backend && ./gradlew build)                     # backend build and tests (Testcontainers needs Docker)
pnpm install && pnpm turbo run lint typecheck test  # JS workspaces
```

`.env.example` lists variable names with fake placeholder values only. Copy it to `compose/.env` if you need overrides.

## Documentation

- [`docs/README.md`](docs/README.md): documentation index
- [`docs/00-decisions.md`](docs/00-decisions.md): decision spine (ADR-030 rev.6 is the current design system)
- [`docs/05-roadmap.md`](docs/05-roadmap.md): phases and milestones
- [`docs/adr/README.md`](docs/adr/README.md): architecture decision records
- [`docs/04-platform.md`](docs/04-platform.md): repository layout and conventions

Contributing: [`CONTRIBUTING.md`](CONTRIBUTING.md). Security reports: [`SECURITY.md`](SECURITY.md).

## License

Copyright (c) 2026 Eric Wijesinghe <EricWijesinghe@hotmail.com>. All rights reserved. Proprietary; see [`LICENSE`](LICENSE).

## Copyright

© 2026 Eric Wijesinghe <EricWijesinghe@hotmail.com>. All rights reserved. Developed for DODA.

The same notice is shown in the web footer, the console login and sidebar, and the customer app legal screen (shared constant `COPYRIGHT_NOTICE` in `packages/config/copyright.ts`).
