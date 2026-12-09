import { CategoryTile, Empty, Failed, Loading, Press, Screen, Txt, color, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { ScrollView, StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { useCategoryTree } from "./useCategoryTree";
import type { CategoryNode } from "./categoryTree";

const openCategory = (id: string, name: string) =>
  router.push({ pathname: "/(shop)/category/[id]", params: { id, name } });

/** Main categories as a vertical list, sub categories as a photo-circle grid (FR-CUS-006, C-22). Tab root and /category. */
export function CategoryHome() {
  const { t } = useT();
  const { tree, loading, error, reload } = useCategoryTree();
  const [mainId, setMainId] = useState<string | undefined>(undefined);
  const main = tree.find((n) => n.id === mainId) ?? tree[0];

  if (loading)
    return (
      <Screen>
        <Loading />
      </Screen>
    );
  if (error)
    return (
      <Screen>
        <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={reload} />
      </Screen>
    );
  if (!main)
    return (
      <Screen>
        <Empty icon="grid" text={t("category.empty")} />
      </Screen>
    );

  return (
    <Screen scroll={false}>
      <Txt variant="headline">{t("category.title")}</Txt>
      <View style={styles.body}>
        <ScrollView style={styles.sidebar} showsVerticalScrollIndicator={false}>
          {tree.map((n) => (
            <MainRow key={n.id} node={n} selected={n.id === main.id} onPress={() => setMainId(n.id)} />
          ))}
        </ScrollView>
        <ScrollView
          style={styles.content}
          contentContainerStyle={styles.grid}
          showsVerticalScrollIndicator={false}
        >
          <Press
            onPress={() => openCategory(main.id, main.name)}
            accessibilityLabel={t("category.all", { name: main.name })}
            style={styles.all}
          >
            <Txt variant="bodyLg" tone={color.brand.bg}>
              {t("category.all", { name: main.name })}
            </Txt>
          </Press>
          {main.children.map((c) => (
            <CategoryTile
              key={c.id}
              label={c.name}
              {...(c.coverImageUrl ? { imageUri: c.coverImageUrl } : {})}
              onPress={() => openCategory(c.id, c.name)}
            />
          ))}
        </ScrollView>
      </View>
    </Screen>
  );
}

function MainRow({
  node,
  selected,
  onPress,
}: {
  node: CategoryNode;
  selected: boolean;
  onPress: () => void;
}) {
  return (
    <Press
      onPress={onPress}
      accessibilityRole="tab"
      accessibilityLabel={node.name}
      accessibilityState={{ selected }}
      style={[styles.mainRow, selected && styles.mainRowOn]}
    >
      <Txt variant="caption" style={selected ? styles.mainTextOn : undefined}>
        {node.name}
      </Txt>
    </Press>
  );
}

const styles = StyleSheet.create({
  body: { flex: 1, flexDirection: "row", gap: space.md, marginTop: space.lg },
  sidebar: { width: 104 },
  content: { flex: 1 },
  grid: { flexDirection: "row", flexWrap: "wrap", gap: space.md, paddingBottom: space.xl },
  all: { width: "100%", paddingVertical: space.sm },
  mainRow: { paddingVertical: space.md, paddingHorizontal: space.sm, borderRadius: radius.lg },
  mainRowOn: { backgroundColor: color.brand.bg },
  mainTextOn: { fontWeight: "700", color: color.brand.onBg },
});
