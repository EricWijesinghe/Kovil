import { lazy, Suspense, type ReactNode } from "react";
import { useWindowDimensions, View } from "react-native";
import { showSellerSidebar } from "./navLayout";

// Loaded with import() only (see SellerNavViews), so the nav labels never land in the shared web chunk.
const SellerSidebar = lazy(() => import("./SellerNavViews").then((m) => ({ default: m.SellerSidebar })));

/** Wraps the seller Stack: sidebar beside the content at 1280px and up, plain content otherwise. */
export function SellerShell({ segments, children }: { readonly segments: readonly string[]; readonly children: ReactNode }) {
  const { width } = useWindowDimensions();
  if (!showSellerSidebar(width, segments)) return <>{children}</>;
  return (
    <View style={{ flex: 1, flexDirection: "row" }}>
      <Suspense fallback={<View style={{ width: 240 }} />}>
        <SellerSidebar segments={segments} />
      </Suspense>
      <View style={{ flex: 1 }}>{children}</View>
    </View>
  );
}
