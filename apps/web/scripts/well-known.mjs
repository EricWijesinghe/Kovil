// Writes public/.well-known/{apple-app-site-association,assetlinks.json} from env at build time (ADR-043).
// A file is emitted only when its identifiers are set; unset ones are skipped with a warning (no placeholder ships). Opt out entirely with KOVIL_WELL_KNOWN_SKIP=1.
import { mkdirSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const TEAM_ID = /^[A-Z0-9]{10}$/;
const PACKAGE = /^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+$/;
const SHA256 = /^(?:[0-9A-F]{2}:){31}[0-9A-F]{2}$/;

export function buildWellKnown(env) {
  const teamId = (env.KOVIL_APPLE_TEAM_ID ?? "").trim();
  const iosBundle = (env.KOVIL_IOS_BUNDLE_ID ?? "com.kovilstyle.app").trim();
  const androidPackage = (env.KOVIL_ANDROID_PACKAGE ?? "com.kovilstyle.app").trim();
  const fingerprints = (env.KOVIL_ANDROID_SHA256 ?? "").split(",").map((f) => f.trim().toUpperCase()).filter(Boolean);
  if (teamId && !TEAM_ID.test(teamId)) throw new Error("KOVIL_APPLE_TEAM_ID must be the 10-character Apple team id");
  if (!PACKAGE.test(iosBundle) || !PACKAGE.test(androidPackage)) throw new Error("bundle id and package name must be reverse-DNS");
  if (fingerprints.length > 0 && !fingerprints.every((f) => SHA256.test(f))) {
    throw new Error("KOVIL_ANDROID_SHA256 must list colon-separated SHA-256 release fingerprints");
  }
  const files = {};
  if (teamId) files["apple-app-site-association"] = JSON.stringify(aasaFor(teamId, iosBundle), null, 2);
  if (fingerprints.length > 0) files["assetlinks.json"] = JSON.stringify(assetlinksFor(androidPackage, fingerprints), null, 2);
  return files;
}

function aasaFor(teamId, iosBundle) {
  return {
    applinks: {
      details: [
        {
          appIDs: [`${teamId}.${iosBundle}`],
          components: [{ "/": "/*/products/*" }, { "/": "/*/campaigns/*" }],
        },
      ],
    },
  };
}

function assetlinksFor(androidPackage, fingerprints) {
  return [
    {
      relation: ["delegate_permission/common.handle_all_urls"],
      target: { namespace: "android_app", package_name: androidPackage, sha256_cert_fingerprints: fingerprints },
    },
  ];
}

function main() {
  if (process.env.KOVIL_WELL_KNOWN_SKIP === "1") return;
  const out = join(dirname(fileURLToPath(import.meta.url)), "..", "public", ".well-known");
  const files = buildWellKnown(process.env);
  for (const name of ["apple-app-site-association", "assetlinks.json"]) {
    if (!(name in files)) console.warn(`well-known: skipping ${name} (identifiers unset)`);
  }
  mkdirSync(out, { recursive: true });
  for (const [name, body] of Object.entries(files)) writeFileSync(join(out, name), `${body}\n`);
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) main();
