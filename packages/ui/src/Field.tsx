import { Ionicons } from "@expo/vector-icons";
import { useState } from "react";
import { Platform, StyleSheet, TextInput, View, type TextInputProps } from "react-native";
import { Glass } from "./Glass";
import { Txt } from "./Txt";
import { color, font, radius, space } from "./tokens";

export function Field({ label, icon, error, style, ...rest }: TextInputProps & {
  label?: string | undefined; icon?: keyof typeof Ionicons.glyphMap; error?: string | undefined;
}) {
  const [focused, setFocused] = useState(false);
  return (
    <View style={{ gap: space.xs }}>
      {/* Prototype v1.3 .fld: 13px bold label, 48px box with a 1px #DDD border and 10px radius. */}
      {label ? <Txt variant="caption" tone={color.text} style={styles.label}>{label}</Txt> : null}
      <Glass radius={radius.lg} style={[styles.box, focused ? styles.focus : null, error ? { borderColor: color.danger } : null]}>
        {icon ? <Ionicons name={icon} size={18} color={color.textDim} /> : null}
        <TextInput
          placeholderTextColor={color.textFaint}
          selectionColor={color.brand.text}
          accessibilityLabel={label ?? rest.placeholder}
          {...rest}
          onFocus={(e) => { setFocused(true); rest.onFocus?.(e); }}
          onBlur={(e) => { setFocused(false); rest.onBlur?.(e); }}
          style={[styles.input, rest.multiline ? { minHeight: 96, textAlignVertical: "top" } : null, style]}
        />
      </Glass>
      {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  label: { fontSize: 13, fontWeight: "700" },
  box: { flexDirection: "row", alignItems: "center", gap: space.sm, paddingHorizontal: space.lg, minHeight: 48, borderColor: color.lineStrong },
  // The brand rim is the focus indicator (3:1 on white); the browser default outline is replaced, not just removed.
  focus: { borderColor: color.brand.text, borderWidth: 1.5 },
  input: { flex: 1, position: "relative", ...(Platform.OS === "web" ? ({ outlineStyle: "none" } as object) : null), color: color.text, fontSize: font.bodyLg, paddingVertical: space.md + 2 },
});
