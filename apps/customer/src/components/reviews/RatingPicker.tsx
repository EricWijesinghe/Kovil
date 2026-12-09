import { Ionicons } from "@expo/vector-icons";
import { Press, color, space } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../../i18n";

const MAX_STARS = 5;

/** Five tappable stars; each is a radio so screen readers announce 1 to 5. */
export function RatingPicker({ value, onChange }: { value: number; onChange: (n: number) => void }) {
  const { t } = useT();
  return (
    <View style={{ flexDirection: "row", gap: space.sm }} accessibilityRole="radiogroup">
      {Array.from({ length: MAX_STARS }, (_, i) => i + 1).map((n) => (
        <Press key={n} onPress={() => onChange(n)} accessibilityRole="radio" accessibilityLabel={t("reviews.stars", { rating: n })}
          accessibilityState={{ selected: value === n }} haptic="light">
          <Ionicons name={n <= value ? "star" : "star-outline"} size={32} color={color.warning.bg} />
        </Press>
      ))}
    </View>
  );
}
