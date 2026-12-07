import { lazy, Suspense, type ComponentType } from "react";

/**
 * Seller screens load on demand. Route files in app/(seller) are thin shells around this so the
 * screen code is a separate web chunk and never lands in the customer's eager bundle (ADR-012, FR-SEL).
 */
export function lazyScreen(load: () => Promise<{ default: ComponentType }>): ComponentType {
  const Screen = lazy(load);
  return function SellerRoute() {
    return (
      <Suspense fallback={null}>
        <Screen />
      </Suspense>
    );
  };
}
