/** Screens a push may open. Anything else (or a malformed payload) opens the dashboard: a payload never picks a URL. */
const ALLOWED = ["/chats", "/claims", "/reports", "/sellers", "/products", "/orders"] as const;
const ID = /^[A-Za-z0-9_-]{1,64}$/;

export function routeFromPush(data: unknown): string {
  if (typeof data !== "object" || data === null) return "/";
  const route = (data as { route?: unknown }).route;
  if (typeof route !== "string") return "/";
  const [base, id, ...rest] = route.split("/").filter(Boolean);
  const root = `/${base ?? ""}`;
  if (rest.length > 0 || !(ALLOWED as readonly string[]).includes(root)) return "/";
  if (id === undefined) return root;
  return ID.test(id) ? `${root}/${id}` : root;
}
