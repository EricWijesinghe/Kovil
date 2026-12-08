import type { SizeRow } from "@/lib/api";
import { t } from "@/lib/messages";
import type { Locale } from "@/lib/locales";
import { formatCmInch } from "@/lib/size";

const COLUMNS = [
  { key: "chestCm", label: "shop.chest" },
  { key: "waistCm", label: "shop.waist" },
  { key: "lengthCm", label: "shop.length" },
] as const;

const cell = (cm: number | undefined) => (cm === undefined ? "" : formatCmInch(cm));

export function SizeChart({ rows, caption, locale }: { rows: SizeRow[]; caption: string; locale: Locale }) {
  return (
    <>
      <table className="k-size-chart">
        <caption>{caption}</caption>
        <thead>
          <tr>
            <th scope="col">{t(locale, "shop.size")}</th>
            {COLUMNS.map((c) => (
              <th key={c.key} scope="col">{t(locale, c.label)}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.size}>
              <th scope="row">{row.size}</th>
              {COLUMNS.map((c) => (
                <td key={c.key}>{cell(row[c.key])}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
      <p className="k-note">{t(locale, "shop.forReference")}</p>
    </>
  );
}
