import { Txt, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { listProductOotd, type CommunityPost } from "../community/communityApi";
import { OotdGrid } from "../community/CommunityFeed";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";

/** OOTD photos tagged with this product, 2-column grid. Hidden when no post tags it (or the load fails). */
export function TaggedOotd({ productId }: { productId: string }) {
  const { t, locale } = useT();
  const { token } = useSession();
  const [posts, setPosts] = useState<CommunityPost[]>([]);

  useEffect(() => {
    let live = true;
    listProductOotd(productId, token ?? null, locale)
      .then((page) => { if (live) setPosts(page.items); })
      .catch(() => {
        // shortcut: tagged OOTD is supplementary; on failure the block is hidden rather than showing an error.
      });
    return () => { live = false; };
  }, [productId, token, locale]);

  if (posts.length === 0) return null;
  return (
    <View style={{ gap: space.md, paddingHorizontal: space.xl }}>
      <Txt variant="title">{t("pdp.ootd.title")}</Txt>
      <OotdGrid posts={posts} />
    </View>
  );
}
