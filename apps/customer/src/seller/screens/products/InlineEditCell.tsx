import { Button, Field, Press } from "@kovil/ui";
import { useState, type ReactNode } from "react";
import { useT } from "../../../i18n";

interface Props {
  /** Shown while not editing; tapping it opens the editor. */
  display: ReactNode;
  /** Current value written into the editor. */
  initial: string;
  /** Returns the number to save, or null when the typed text is not valid. */
  parse: (text: string) => number | null;
  /** Saves the parsed value; a rejection is shown through describeError. */
  onSave: (value: number) => Promise<void>;
  describeError: (e: unknown) => string;
  keyboardType?: "number-pad";
  accessibilityLabel: string;
}

/** Tap-to-edit list cell (S-15): the value opens an inline field with Save and Cancel. */
export function InlineEditCell({ display, initial, parse, onSave, describeError, keyboardType = "number-pad", accessibilityLabel }: Props) {
  const { t } = useT();
  const [editing, setEditing] = useState(false);
  const [text, setText] = useState(initial);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const open = () => {
    setText(initial);
    setError(null);
    setEditing(true);
  };
  const save = async () => {
    const value = parse(text);
    if (value === null) {
      setError(t("seller.product.quickEdit.invalid"));
      return;
    }
    setBusy(true);
    try {
      await onSave(value);
      setEditing(false);
    } catch (e) {
      setError(describeError(e));
    } finally {
      setBusy(false);
    }
  };

  if (!editing) {
    return (
      <Press onPress={open} accessibilityRole="button" accessibilityLabel={accessibilityLabel}>
        {display}
      </Press>
    );
  }
  return (
    <>
      <Field
        label={accessibilityLabel}
        value={text}
        onChangeText={setText}
        keyboardType={keyboardType}
        error={error ?? undefined}
        editable={!busy}
      />
      <Button label={t("seller.product.quickEdit.save")} kind="primary" busy={busy} disabled={busy} onPress={save} />
      <Button label={t("seller.product.quickEdit.cancel")} kind="glass" disabled={busy} onPress={() => setEditing(false)} />
    </>
  );
}
