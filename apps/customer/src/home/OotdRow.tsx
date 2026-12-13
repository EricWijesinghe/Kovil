import { color, Press, radius, space, Txt } from "@kovil/ui";
import { Image } from "expo-image";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { ScrollView, StyleSheet, View } from "react-native";
import { listPosts, type CommunityPost } from "../community/communityApi";
import { useT } from "../i18n";
import { SectionHeader } from "./SectionHeader";

const TILE_WIDTH = 120;
const ROW_LIMIT = 8;

/** "Trending OOTD" row (prototype c-home .hs): photo posts, author and likes; hidden when there are none. */
export function OotdRow({ token }: { token: string | undefined }) {
  const { t, locale } = useT();
  const [posts, setPosts] = useState<CommunityPost[]>([]);
  useEffect(() => {
    let live = true;
    // Optional row: a failed load hides it instead of blocking home.
    listPosts(token ?? null, "OOTD", null, null, locale)
      .then((page) => live && setPosts(page.items.filter((p) => p.photoUrl).slice(0, ROW_LIMIT)))
      .catch(() => live && setPosts([]));
    return () => {
      live = false;
    };
  }, [token, locale]);
  if (posts.length === 0) return null;
  return (
    <View style={styles.wrap}>
      <SectionHeader title={t("homeHw.trendingOotd")} seeAll={t("homeHw.seeAll")} onSeeAll={() => router.push("/(shop)/(tabs)/community")} />
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.row}>
        {posts.map((p) => (
          <Press key={p.id} onPress={() => router.push(`/(shop)/community/post/${p.id}`)} accessibilityLabel={p.authorName} style={styles.tile}>
            <Image source={{ uri: p.photoUrl ?? "" }} style={styles.photo} contentFit="cover" accessible={false} />
            <Txt variant="caption" numberOfLines={1}>
              {`${p.authorCountry ? `${p.authorCountry} ` : ""}${p.authorName} · ♡ ${p.likeCount}`}
            </Txt>
          </Press>
        ))}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  row: { gap: space.sm },
  tile: { width: TILE_WIDTH, gap: space.xs },
  photo: { width: TILE_WIDTH, height: (TILE_WIDTH * 5) / 4, borderRadius: radius.sm, backgroundColor: color.line },
});
