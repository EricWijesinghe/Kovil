/** Prototype `.kc`: white card, 13px label, 28px number. Pink only for numbers that need action or pay. */
export function StatCard({
  label,
  value,
  note,
  tone,
}: {
  readonly label: string;
  readonly value: string;
  readonly note?: string | undefined;
  readonly tone?: "pink";
}) {
  return (
    <div className="rounded-xl border border-rule bg-canvas px-4 py-3.5">
      <div className="text-[13px] text-[#666666]">{label}</div>
      <div className={`mt-1 text-[28px] leading-[1.2] font-bold tabular-nums ${tone === "pink" ? "text-[#E5226F]" : ""}`}>{value}</div>
      {note !== undefined && <div className="mt-1 text-xs text-[#888888]">{note}</div>}
    </div>
  );
}
