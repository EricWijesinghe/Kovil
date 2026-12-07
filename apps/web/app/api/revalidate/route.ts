import { revalidatePath } from "next/cache";
import { NextResponse } from "next/server";
import { parseProductId, productPaths, secretMatches } from "@/lib/revalidate";

// Called by the API on ProductChanged (F14-02). Fails closed: no REVALIDATE_SECRET, no purge.
export const dynamic = "force-dynamic";

export async function POST(request: Request): Promise<NextResponse> {
  const secret = process.env.REVALIDATE_SECRET ?? "";
  if (!secret) return NextResponse.json({ error: "not_configured" }, { status: 503 });
  if (!secretMatches(request.headers.get("x-revalidate-secret"), secret)) {
    return NextResponse.json({ error: "unauthorized" }, { status: 401 });
  }
  const id = parseProductId(await request.json().catch(() => null));
  if (!id) return NextResponse.json({ error: "invalid_product_id" }, { status: 400 });
  const paths = productPaths(id);
  for (const path of paths) revalidatePath(path, "page");
  return NextResponse.json({ revalidated: paths.length });
}
