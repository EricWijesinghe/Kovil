import { color, Empty, Failed, listEntering, space, type useScrollOffset } from "@kovil/ui";
import type { ReactElement } from "react";
import { RefreshControl, StyleSheet, useWindowDimensions } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import Animated, { useReducedMotion } from "react-native-reanimated";
import type { ProductSummary } from "../api/types";
import { ProductTile } from "../components/ProductTile";
import { useT } from "../i18n";
import { CONTENT_MAX_WIDTH, gridColumns, tileWidth } from "./layout";
import type { FeedState } from "./useFeed";
import { SkeletonGrid } from "./SkeletonTile";

const FIRST_PAGE_SKELETONS = 6;
const NEXT_PAGE_SKELETONS = 2;
const BOTTOM_CLEARANCE = 120;
/** Stagger restarts each page so later pages do not wait behind earlier rows. */
const STAGGER_WINDOW = 8;

interface Props {
  header: ReactElement | undefined;
  feed: FeedState;
  onOpen: (p: ProductSummary) => void;
  onScroll?: ReturnType<typeof useScrollOffset>["onScroll"];
  /** Tiles to show (defaults to the whole feed); the home screen passes the feed after its top grid. */
  items?: readonly ProductSummary[];
  /** When false the list does not page the feed (guests' New this week is one page). */
  paged?: boolean;
}

/** Infinite two/four-column product grid with pull-to-refresh, skeletons and reduced-motion-aware entrance. */
export function DiscoveryList({ header, feed, onOpen, onScroll, items, paged = true }: Props) {
  const { t } = useT();
  const { width } = useWindowDimensions();
  const insets = useSafeAreaInsets();
  const cols = gridColumns(width);
  const tile = tileWidth(width, cols);

  const empty = feed.loading ? (
    <SkeletonGrid count={FIRST_PAGE_SKELETONS} width={tile} />
  ) : feed.error ? (
    <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={feed.refresh} />
  ) : (
    <Empty text={t("shop.empty")} />
  );

  return (
    <Animated.FlatList
      key={cols}
      numColumns={cols}
      data={feed.loading || feed.error ? [] : (items ?? feed.items)}
      keyExtractor={(p) => p.id}
      renderItem={({ item, index }) => <FeedTile p={item} index={index} width={tile} onOpen={onOpen} />}
      columnWrapperStyle={styles.wrapper}
      ListHeaderComponent={header}
      ListEmptyComponent={empty}
      ListFooterComponent={paged && feed.loadingMore ? <SkeletonGrid count={NEXT_PAGE_SKELETONS} width={tile} /> : undefined}
      onEndReached={paged ? feed.loadMore : undefined}
      onEndReachedThreshold={0.5}
      refreshControl={<RefreshControl refreshing={feed.refreshing} onRefresh={feed.refresh} tintColor={color.warning.bg} />}
      contentContainerStyle={[styles.content, { paddingBottom: BOTTOM_CLEARANCE + insets.bottom }]}
      showsVerticalScrollIndicator={false}
      keyboardShouldPersistTaps="handled"
      onScroll={onScroll}
      scrollEventThrottle={16}
    />
  );
}

function FeedTile({ p, index, width, onOpen }: { p: ProductSummary; index: number; width: number; onOpen: (p: ProductSummary) => void }) {
  const reduced = useReducedMotion() ?? false;
  return (
    <Animated.View entering={listEntering(index % STAGGER_WINDOW, reduced)}>
      <ProductTile p={p} width={width} onPress={() => onOpen(p)} />
    </Animated.View>
  );
}

const styles = StyleSheet.create({
  content: { padding: space.lg, paddingBottom: BOTTOM_CLEARANCE, width: "100%", maxWidth: CONTENT_MAX_WIDTH, alignSelf: "center", gap: space.md },
  wrapper: { gap: space.md },
});
