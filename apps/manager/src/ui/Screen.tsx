import { color, space } from "@kovil/ui";
import type { ReactNode } from "react";
import { RefreshControl, ScrollView, View } from "react-native";
import { AppBar } from "./Kit";

/** White content under the dark app bar. Pull to refresh when `onRefresh` is given. */
export function Screen({
  title,
  back,
  children,
  onRefresh,
  refreshing = false,
  header,
  padded = true,
}: {
  title?: string;
  back?: boolean;
  children: ReactNode;
  onRefresh?: () => void;
  refreshing?: boolean;
  header?: ReactNode;
  padded?: boolean;
}) {
  return (
    <View style={{ flex: 1, backgroundColor: color.light.bg }}>
      <AppBar {...(title === undefined ? {} : { title })} back={!!back} />
      {header}
      <ScrollView
        keyboardShouldPersistTaps="handled"
        contentContainerStyle={
          padded
            ? { padding: space.lg, gap: space.md, paddingBottom: space.xxl }
            : { paddingBottom: space.xxl }
        }
        refreshControl={
          onRefresh ? <RefreshControl refreshing={refreshing} onRefresh={onRefresh} /> : undefined
        }
      >
        {children}
      </ScrollView>
    </View>
  );
}
