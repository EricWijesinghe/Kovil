import { type ReactNode } from "react";
import { useWindowDimensions, View } from "react-native";
import { SellerSidebar } from "./SellerSidebar";
import { showSellerSidebar } from "./nav";

/** Wraps the seller Stack: sidebar beside the content at 1280px and up, plain content otherwise. */
export function SellerShell({ segments, children }: { readonly segments: readonly string[]; readonly children: ReactNode }) {
  const { width } = useWindowDimensions();
  if (!showSellerSidebar(width, segments)) return <>{children}</>;
  return (
    <View style={{ flex: 1, flexDirection: "row" }}>
      <SellerSidebar segments={segments} />
      <View style={{ flex: 1 }}>{children}</View>
    </View>
  );
}
