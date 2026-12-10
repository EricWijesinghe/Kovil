/** Prototype `.seg0`: grey track, white selected segment. Buttons expose aria-pressed for the selected one. */
export function Segmented<T extends string | number>({
  options,
  value,
  onChange,
  label,
}: {
  readonly options: readonly { readonly value: T; readonly label: string }[];
  readonly value: T;
  readonly onChange: (next: T) => void;
  readonly label: string;
}) {
  return (
    <div role="group" aria-label={label} className="inline-flex rounded-[10px] bg-[#f4f4f5] p-[3px]">
      {options.map((o) => (
        <button
          key={o.value}
          type="button"
          aria-pressed={o.value === value}
          onClick={() => onChange(o.value)}
          className={`rounded-lg px-3.5 py-2 text-[13px] ${o.value === value ? "bg-canvas font-bold text-ink" : "text-[#888888]"}`}
        >
          {o.label}
        </button>
      ))}
    </div>
  );
}
