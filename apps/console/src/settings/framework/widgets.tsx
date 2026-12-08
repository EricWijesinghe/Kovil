import { useState, type ChangeEvent } from "react";

export interface WidgetProps<T> {
  id: string;
  value: T;
  disabled: boolean;
  onChange: (next: T) => void;
}

const FIELD_CLASS = "w-full rounded-xl border border-[rgba(60,60,67,0.16)] bg-white px-3 py-2 text-[#1D1D1F] focus-visible:outline-2 focus-visible:outline-[#1D1D1F]";

/** Colour picker: native swatch plus hex text, kept in sync. Value is `#RRGGBB`. */
export function ColorWidget({ id, value, disabled, onChange }: WidgetProps<string>) {
  return (
    <div className="flex items-center gap-2">
      <input id={id} type="color" aria-label={`${id}-swatch`} value={/^#[0-9A-Fa-f]{6}$/.test(value) ? value : "#000000"} disabled={disabled}
        onChange={(e: ChangeEvent<HTMLInputElement>) => onChange(e.target.value.toUpperCase())} className="h-9 w-12 cursor-pointer rounded-lg border-0 bg-transparent" />
      <input type="text" aria-label={`${id}-hex`} value={value} disabled={disabled} maxLength={7} className={FIELD_CLASS}
        onChange={(e) => onChange(e.target.value)} />
    </div>
  );
}

/** CIDR list: one entry per line. Local text state keeps a trailing newline while typing. */
export function CidrListWidget({ id, value, disabled, onChange }: WidgetProps<readonly string[]>) {
  const [text, setText] = useState(value.join("\n"));
  return (
    <textarea id={id} rows={4} spellCheck={false} disabled={disabled} value={text} className={`${FIELD_CLASS} font-mono text-sm`}
      onChange={(e) => {
        setText(e.target.value);
        onChange(e.target.value.split("\n").map((l) => l.trim()).filter(Boolean));
      }} />
  );
}

/** Template editor: multi-line text with a live character count against the spec's maxChars. */
export function TemplateWidget({ id, value, disabled, onChange, maxChars }: WidgetProps<string> & { maxChars?: number | undefined }) {
  return (
    <div className="flex flex-col gap-1">
      <textarea id={id} rows={5} disabled={disabled} value={value} className={FIELD_CLASS} onChange={(e) => onChange(e.target.value)} />
      {maxChars !== undefined && <span className="self-end text-xs text-[#6E6E73]">{value.length}/{maxChars}</span>}
    </div>
  );
}
