import { color } from "@kovil/ui";
import { Image } from "expo-image";
import { StyleSheet, View } from "react-native";

const SIZE = 56;

/** Photo circle for a category (design guide: photo circles, no illustrations). */
export function CategoryPhoto({ uri }: { uri: string | undefined }) {
  return (
    <View style={styles.circle} accessible={false}>
      {uri ? <Image source={uri} style={StyleSheet.absoluteFill} contentFit="cover" transition={250} /> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  circle: { width: SIZE, height: SIZE, borderRadius: SIZE / 2, overflow: "hidden", backgroundColor: color.surface.calm.bg },
});
