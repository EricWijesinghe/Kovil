/** Label and value on one line; used by the questionnaire and the refund modal. */
export function KvRow({ label, value }: { label: string; value: string }) {
  return (
    <p className="flex justify-between gap-3">
      <span className="text-dim">{label}</span>
      <span className="text-right tabular-nums">{value}</span>
    </p>
  );
}
