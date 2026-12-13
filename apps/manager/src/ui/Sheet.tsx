import { color, radius, space, Txt } from "@kovil/ui";
import type { ReactNode } from "react";
import { KeyboardAvoidingView, Modal, Platform, Pressable, ScrollView, StyleSheet, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { admin } from "./palette";

/** Bottom sheet modal on a flat scrim (prototype modal adapted to mobile). No blur or shadow. */
export function Sheet({
  visible,
  title,
  danger,
  onClose,
  children,
}: {
  visible: boolean;
  title: string;
  danger?: boolean;
  onClose: () => void;
  children: ReactNode;
}) {
  const insets = useSafeAreaInsets();
  return (
    <Modal visible={visible} transparent animationType="slide" onRequestClose={onClose}>
      <KeyboardAvoidingView behavior={Platform.OS === "ios" ? "padding" : undefined} style={styles.fill}>
        <Pressable style={styles.scrim} accessibilityLabel="close" onPress={onClose} />
        <View style={[styles.sheet, { paddingBottom: insets.bottom + space.lg }]} accessibilityViewIsModal>
          <Txt variant="headline" tone={danger ? admin.red : color.text} accessibilityRole="header">
            {title}
          </Txt>
          <ScrollView keyboardShouldPersistTaps="handled" contentContainerStyle={{ gap: space.md }}>
            {children}
          </ScrollView>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

/** Radio list (prototype `.rd`). */
export function Radios<K extends string>({
  options,
  value,
  onChange,
}: {
  options: { key: K; label: string }[];
  value: K | "";
  onChange: (k: K) => void;
}) {
  return (
    <View accessibilityRole="radiogroup" style={{ gap: space.xs }}>
      {options.map((o) => {
        const on = o.key === value;
        return (
          <Pressable
            key={o.key}
            accessibilityRole="radio"
            accessibilityState={{ checked: on }}
            onPress={() => onChange(o.key)}
            style={styles.radio}
          >
            <View style={[styles.ring, on ? styles.ringOn : null]}>
              {on ? <View style={styles.pip} /> : null}
            </View>
            <Txt variant="bodyLg" style={{ fontWeight: on ? "700" : "400" }}>
              {o.label}
            </Txt>
          </Pressable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1, justifyContent: "flex-end" },
  scrim: { ...StyleSheet.absoluteFill, backgroundColor: color.scrim },
  sheet: {
    backgroundColor: color.light.bg,
    borderTopStartRadius: radius.sheet,
    borderTopEndRadius: radius.sheet,
    padding: space.lg,
    gap: space.md,
    maxHeight: "90%",
  },
  radio: { flexDirection: "row", alignItems: "center", gap: space.md, paddingVertical: space.sm },
  ring: {
    width: 20,
    height: 20,
    borderRadius: 10,
    borderWidth: 1.5,
    borderColor: color.lineStrong,
    alignItems: "center",
    justifyContent: "center",
  },
  ringOn: { borderColor: color.text },
  pip: { width: 10, height: 10, borderRadius: 5, backgroundColor: color.text },
});
