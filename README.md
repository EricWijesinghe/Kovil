# KOVIL

**Multi-vendor commerce for foreigners and newcomers living in Korea.**

Clothing first, then food, USIM/eSIM, daily goods, and Korean-living services.

[![Java 21](https://img.shields.io/badge/Java-21-E76F00?logo=openjdk&logoColor=white)](docs/04-platform.md)
[![Spring Boot 4.2](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot&logoColor=white)](docs/04-platform.md)
[![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)](docs/04-platform.md)
[![Expo SDK 58](https://img.shields.io/badge/Expo-SDK%2058-000020?logo=expo&logoColor=white)](docs/04-platform.md)
[![React 19](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)](docs/04-platform.md)
[![Next.js](https://img.shields.io/badge/Next.js-App%20Router-000000?logo=nextdotjs&logoColor=white)](docs/04-platform.md)
[![Terraform](https://img.shields.io/badge/Terraform-AWS-7B42BC?logo=terraform&logoColor=white)](docs/03-architecture.md)
[![License](https://img.shields.io/badge/license-all%20rights%20reserved-lightgrey)](LICENSE)

![Customer home on desktop](https://raw.githubusercontent.com/EricWijesinghe/Kovil/clips/docs/screenshots/customer-en-desktop-home.webp)

**Status:** Phase 0 (foundation) in progress. See [`docs/PROGRESS.md`](docs/PROGRESS.md).

## Features

| | |
|---|---|
| 🛍️ **Multi-vendor catalogue** | Sellers list products; customers shop one storefront in Korean or English. |
| 📱 **Customer app** | Expo and React Native app with product sheets, search and cart. |
| 🧾 **Seller and admin console** | Review queue, approvals and dashboards in a Vite and React PWA. |
| 🌐 **Public website** | Next.js App Router on Cloudflare, bilingual home and product pages. |
| 💳 **Payments and messaging** | Toss Payments and SOLAPI, mocked locally through WireMock. |
| 🧩 **Contract-first API** | OpenAPI 3.1 in `packages/api` drives every client. |

## Screenshots

| Customer, English | Customer, Korean | Console, English | Website, English |
|---|---|---|---|
| ![Customer home, mobile](https://raw.githubusercontent.com/EricWijesinghe/Kovil/clips/docs/screenshots/customer-en-mobile-home.webp) | ![Product page, Korean](https://raw.githubusercontent.com/EricWijesinghe/Kovil/clips/docs/screenshots/customer-ko-mobile-product.webp) | ![Console dashboard](https://raw.githubusercontent.com/EricWijesinghe/Kovil/clips/docs/screenshots/console-en-desktop.webp) | ![Website home](https://raw.githubusercontent.com/EricWijesinghe/Kovil/clips/docs/screenshots/web-en-desktop-home.webp) |

Motion clips and the full gallery are in [`docs/clips/`](https://github.com/EricWijesinghe/Kovil/tree/clips/docs/clips) on the `clips` branch.

## Live demo

Demo data only. No backend and no payments. Built from `main` by [`pages-demo.yml`](.github/workflows/pages-demo.yml).

- [Demo landing and gallery](https://ericwijesinghe.github.io/Kovil/)
- [Customer app](https://ericwijesinghe.github.io/Kovil/app/)
- [Console](https://ericwijesinghe.github.io/Kovil/console/)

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
- [`docs/00-decisions.md`](docs/00-decisions.md): decision spine
- [`docs/05-roadmap.md`](docs/05-roadmap.md): phases and milestones
- [`docs/adr/README.md`](docs/adr/README.md): architecture decision records
- [`docs/04-platform.md`](docs/04-platform.md): repository layout and conventions

Contributing: [`CONTRIBUTING.md`](CONTRIBUTING.md). Security reports: [`SECURITY.md`](SECURITY.md).

## License

Copyright (c) 2026 Eric Wijesinghe. All rights reserved. Proprietary; see [`LICENSE`](LICENSE).
