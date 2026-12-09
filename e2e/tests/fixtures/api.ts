import { readdirSync, readFileSync } from "node:fs";
import { join, relative, sep } from "node:path";
import { fileURLToPath } from "node:url";
import { expect, type Page, type Route } from "@playwright/test";

// Test-only API stubs. The apps under test are the real builds pointed at API_ORIGIN (an unresolvable
// placeholder, see e2e.yml); every call they make is answered here from an explicit JSON fixture or fails the test.
//
// Fixture layout mirrors openapi.yaml paths: fixtures/api/v1/products/{id}/GET.json answers GET /v1/products/:id.
// A fixture file is { "status"?: number, "body"?: unknown }. Specs override per call with the `overrides` map.

export const API_ORIGIN = (process.env.API_ORIGIN ?? "https://api.kovil.invalid").replace(/\/+$/, "");

export interface ApiResponse {
  status?: number;
  body?: unknown;
}

/** Keyed "METHOD /openapi/path/{param}", e.g. "GET /v1/products/{id}". */
export type ApiOverrides = Record<string, ApiResponse>;

interface Stub {
  key: string;
  method: string;
  pattern: RegExp;
  response: ApiResponse;
}

const ROOT = fileURLToPath(new URL("./api/", import.meta.url));

function toStub(key: string, response: ApiResponse): Stub {
  const [method, path] = key.split(" ") as [string, string];
  const source = path.replace(/[.*+?^$()|[\]\\]/g, "\\$&").replace(/\{[^}]+\}/g, "[^/]+");
  return { key, method, pattern: new RegExp(`^${source}$`), response };
}

function loadFixtures(dir: string): Stub[] {
  return readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const full = join(dir, entry.name);
    if (entry.isDirectory()) return loadFixtures(full);
    const method = entry.name.replace(/\.json$/, "");
    const path = `/${relative(ROOT, dir).split(sep).join("/")}`;
    return [toStub(`${method} ${path}`, JSON.parse(readFileSync(full, "utf8")) as ApiResponse)];
  });
}

const FIXTURES = loadFixtures(ROOT);

/** A fixture by key ("GET /v1/orders/{id}"), for specs that override one field of it. */
export function fixture(key: string): ApiResponse {
  const stub = FIXTURES.find((s) => s.key === key);
  if (!stub) throw new Error(`no fixture ${key}`);
  return structuredClone(stub.response);
}

function cors(route: Route): Record<string, string> {
  return {
    "access-control-allow-origin": route.request().headers().origin ?? "*",
    "access-control-allow-credentials": "true",
    "access-control-allow-headers": "accept, accept-language, authorization, content-type, idempotency-key, x-step-up-token",
    "access-control-allow-methods": "GET, POST, PATCH, PUT, DELETE, OPTIONS",
  };
}

/** Static paths win over templated ones ("/v1/orders/mine" before "/v1/orders/{id}"). */
const specificity = (stub: Stub) => stub.key.split("{").length;

/**
 * Answers every request to API_ORIGIN from fixtures. An unmocked call gets a 501 problem and fails the
 * test (soft, so the rest of the spec still reports), so no screen silently renders without its data.
 */
export async function mockApi(page: Page, overrides: ApiOverrides = {}): Promise<void> {
  const stubs = [...Object.entries(overrides).map(([key, res]) => toStub(key, res)), ...FIXTURES].sort(
    (a, b) => specificity(a) - specificity(b),
  );
  const glob = `${API_ORIGIN}/**`;
  await page.unroute(glob); // replace an earlier mockApi on this page, never stack handlers
  await page.route(glob, async (route) => {
    const request = route.request();
    if (request.method() === "OPTIONS") return route.fulfill({ status: 204, headers: cors(route) });
    const path = new URL(request.url()).pathname;
    const stub = stubs.find((s) => s.method === request.method() && s.pattern.test(path));
    if (!stub) {
      expect.soft(`${request.method()} ${path}`, "unmocked API call: add a fixture under e2e/tests/fixtures/api").toBe(
        "a fixture",
      );
      return route.fulfill({ status: 501, headers: cors(route), json: { code: "UNMOCKED" } });
    }
    const { status = 200, body } = stub.response;
    if (body === undefined) return route.fulfill({ status, headers: cors(route) });
    return route.fulfill({ status, headers: cors(route), json: body });
  });
}
