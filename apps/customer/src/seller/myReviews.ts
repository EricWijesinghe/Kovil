import { listMyProducts } from "../api/catalog";
import { listProductReviews, type ReviewView } from "../api/sellerOps";

/**
 * Published reviews across my products, newest first.
 * shortcut: no seller reviews-list endpoint in openapi, so one request per product and first page (20) only; upgrade when GET /v1/seller/reviews exists.
 */
export async function listMyProductReviews(token: string | undefined): Promise<ReviewView[]> {
  const products = await listMyProducts(token);
  const pages = await Promise.all(products.map((p) => listProductReviews(p.id)));
  return pages
    .flatMap((page) => page.items)
    .sort((a, b) => b.createdAt.localeCompare(a.createdAt));
}
