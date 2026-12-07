/** Labelled native select; the glass input styling matches ui/primitives Field. */
export function Select({
  label,
  value,
  options,
  onChange,
}: {
  label: string;
  value: string;
  options: [string, string][];
  onChange: (value: string) => void;
}) {
  return (
    <label className="flex flex-col gap-1.5 text-sm">
      <span className="font-medium text-white/90">{label}</span>
      <select className="glass min-h-11 px-3 text-white" value={value} onChange={(e) => onChange(e.target.value)}>
        {options.map(([v, text]) => (
          <option key={v} value={v} className="bg-ink">{text}</option>
        ))}
      </select>
    </label>
  );
}
