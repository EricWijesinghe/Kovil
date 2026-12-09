import { Ionicons } from "@expo/vector-icons";
import { Txt, color, space } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../../i18n";

const MAX_STARS = 5;

/** Five icons plus a spoken label; the number is repeated as text so it never depends on the icons alone. */
export function RatingStars({ rating }: { rating: number }) {
  const { t } = useT();
  const filled = Math.round(rating);
  return (
    <View accessible accessibilityRole="image" accessibilityLabel={t("reviews.stars", { rating: rating.toFixed(1) })}
      style={{ flexDirection: "row", alignItems: "center", gap: space.xs }}>
      {Array.from({ length: MAX_STARS }, (_, i) => (
        <Ionicons key={i} name={i < filled ? "star" : "star-outline"} size={16} color={color.warning.bg} />
      ))}
      <Txt variant="caption" dim>{rating.toFixed(1)}</Txt>
    </View>
  );
}
