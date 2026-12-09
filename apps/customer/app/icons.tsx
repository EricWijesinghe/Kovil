import { Redirect } from "expo-router";
import { ICON_NAMES, GlassIcon, Icon, LikeIcon, Screen, Txt, color, space, type IconName } from "@kovil/ui";
import { useState } from "react";
import { Pressable, StyleSheet, View } from "react-native";
import { DEMO } from "../src/api/config";

// Icon showcase for visual QA and clips. Demo mode only: the route redirects everywhere else.
const TIER_SAMPLES: readonly IconName[] = ["bag", "heart", "ticket", "flame", "shield-check", "truck"];

export default function IconsShowcase() {
  const [liked, setLiked] = useState(false);
  if (!DEMO) return <Redirect href="/" />;
  return (
    <Screen>
      <Txt variant="title">Icons</Txt>
      <Txt variant="caption" dim>Outline and filled, original set on a 24 grid</Txt>
      <View style={styles.grid}>
        {ICON_NAMES.map((name) => (
          <View key={name} style={styles.cell}>
            <Icon name={name} size={24} color={color.text} />
            <Icon name={name} size={24} color={color.text} filled />
            <Txt variant="caption" dim>{name}</Txt>
          </View>
        ))}
      </View>
      <Txt variant="caption" dim>Glass tiers</Txt>
      <View style={styles.row}>
        {TIER_SAMPLES.map((name) => (
          <GlassIcon key={`frosted-${name}`} name={name} tier="frosted" label={name} onPress={() => undefined} />
        ))}
      </View>
      <View style={styles.row}>
        {TIER_SAMPLES.map((name) => (
          <GlassIcon key={`tile-${name}`} name={name} tier="tile" label={name} />
        ))}
      </View>
      <View style={styles.row}>
        {TIER_SAMPLES.map((name) => (
          <GlassIcon key={`jelly-${name}`} name={name} tier="jelly" label={name} />
        ))}
      </View>
      <Txt variant="caption" dim>Like</Txt>
      <Pressable onPress={() => setLiked((v) => !v)} accessibilityRole="button" accessibilityLabel="toggle like" style={styles.like}>
        <LikeIcon liked={liked} size={32} fill={color.brand.bg} stroke={color.text} />
      </Pressable>
    </Screen>
  );
}

const styles = StyleSheet.create({
  grid: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
  cell: { width: 96, alignItems: "center", gap: space.xs, paddingVertical: space.sm },
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.md, alignItems: "center" },
  like: { minWidth: 44, minHeight: 44, alignItems: "center", justifyContent: "center" },
});
