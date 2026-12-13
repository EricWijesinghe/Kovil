/** Pure URL model of Expo Router files, used to catch two screens answering the same URL. */

const GROUP = /^\(.+\)$/;
const SCREEN_FILE = /\.(tsx|ts|jsx|js)$/;

/** URL for a route file path relative to app/, or null for layouts and special files. */
export function routeUrl(file: string): string | null {
  const parts = file.replace(/\\/g, "/").replace(SCREEN_FILE, "").split("/");
  const name = parts[parts.length - 1] ?? "";
  if (name === "_layout" || name.startsWith("+")) return null;
  const segments = parts.filter((p) => !GROUP.test(p));
  if (segments[segments.length - 1] === "index") segments.pop();
  return `/${segments.join("/")}`;
}

/** URLs claimed by more than one route file, each with the files that claim it. */
export function collidingUrls(files: readonly string[]): Record<string, string[]> {
  const byUrl = new Map<string, string[]>();
  for (const file of files) {
    const url = routeUrl(file);
    if (url === null) continue;
    byUrl.set(url, [...(byUrl.get(url) ?? []), file]);
  }
  return Object.fromEntries([...byUrl].filter(([, claimants]) => claimants.length > 1));
}
