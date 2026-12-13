import type { RowResult } from "../orderActions";
import { useT } from "../i18n";
import { shortId } from "../orderRules";

/**
 * Result of a bulk write: a success line, or the failed orders. `describe` turns a server problem code into the
 * sentence a seller reads; without it the code itself is listed.
 */
export function BatchReport({
  results,
  describe,
}: {
  readonly results: readonly RowResult[] | null;
  readonly describe?: (code: string | undefined) => string;
}) {
  const { t } = useT();
  if (results === null) return null;
  const failed = results.filter((r) => !r.ok);
  if (failed.length === 0) {
    return <p role="status" className="mb-3 text-sm font-semibold">{t("batch.done", { count: results.length })}</p>;
  }
  return (
    <div role="alert" className="mb-3 rounded-[10px] bg-[#FEF3F2] p-3 text-sm text-[#B42318]">
      <p className="font-bold">{t("batch.failed", { count: failed.length })}</p>
      <ul className="mt-1 list-disc pl-5 text-xs">
        {failed.map((r) => (
          <li key={r.id}>{t("batch.rowError", { id: shortId(r.id), code: describe ? describe(r.code) : (r.code ?? "") })}</li>
        ))}
      </ul>
    </div>
  );
}
