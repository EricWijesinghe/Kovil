import { color, font, radius, space, Txt } from "@kovil/ui";
import { StyleSheet, TextInput, View, type TextInputProps } from "react-native";

/** Plain bordered input (prototype `.pf`): label above, white field, hairline border. */
export function Input({ label, ...rest }: TextInputProps & { label?: string }) {
  return (
    <View style={{ gap: space.xs }}>
      {label ? (
        <Txt variant="caption" dim>
          {label}
        </Txt>
      ) : null}
      <TextInput
        placeholderTextColor={color.textFaint}
        accessibilityLabel={label ?? rest.placeholder}
        {...rest}
        style={[styles.input, rest.multiline ? styles.multi : null, rest.style]}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  input: {
    borderWidth: 1,
    borderColor: color.lineStrong,
    borderRadius: radius.lg,
    paddingHorizontal: space.md,
    paddingVertical: space.md,
    fontSize: font.bodyLg,
    color: color.text,
    backgroundColor: color.light.bg,
  },
  multi: { minHeight: 96, textAlignVertical: "top" },
});
