import { Platform, Text, type TextProps, type TextStyle } from "react-native";
import { color, font } from "./tokens";
import { fontFamily } from "./fontFamily";

type Variant = "display" | "headline" | "title" | "bodyLg" | "body" | "caption" | "price";

// Korean: break between eojeol (word) units, not inside them. Web-only CSS; native uses the platform breaker.
const KO_BREAK = (Platform.OS === "web" ? { wordBreak: "keep-all", overflowWrap: "break-word" } : {}) as TextStyle;

const weight: Record<Variant, "400" | "600" | "700" | "800"> = {
  display: "800", headline: "700", title: "700", bodyLg: "600", body: "400", caption: "400", price: "800",
};

export function Txt({ variant = "body", dim, faint, tone, style, ...rest }: TextProps & {
  variant?: Variant; dim?: boolean | undefined; faint?: boolean | undefined; tone?: string | undefined;
}) {
  const c = tone ?? (faint ? color.textFaint : dim ? color.textDim : color.text);
  return (
    <Text
      {...rest}
      maxFontSizeMultiplier={1.6}
      style={[{ color: c, fontFamily: fontFamily.body[weight[variant]], fontSize: font[variant], fontWeight: weight[variant], letterSpacing: variant === "display" ? -0.6 : 0, writingDirection: "auto" }, KO_BREAK, style]}
    />
  );
}
