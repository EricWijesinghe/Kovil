import { radius, Skeleton, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";

/** Tile body under the image, matches ProductTile's text block height. */
const BODY_HEIGHT = 80;

/** Loading placeholder: shared Skeleton shimmer sized like a product card. */
export function SkeletonTile({ width }: { width: number }) {
  return <Skeleton width={width} height={width + BODY_HEIGHT} borderRadius={radius.lg} />;
}

/** Wrapping row of placeholders for first load and next-page load. */
export function SkeletonGrid({ count, width }: { count: number; width: number }) {
  return (
    <View style={styles.row}>
      {Array.from({ length: count }, (_, i) => <SkeletonTile key={i} width={width} />)}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
});
