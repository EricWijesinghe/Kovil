import type { SizeChart as Chart } from "@/lib/api";

export function SizeChart({ chart, caption }: { chart: Chart; caption: string }) {
  return (
    <table className="k-size-chart">
      <caption>{caption}</caption>
      <thead>
        <tr>
          {chart.headers.map((h) => (
            <th key={h} scope="col">
              {h}
            </th>
          ))}
        </tr>
      </thead>
      <tbody>
        {chart.rows.map((row, i) => (
          <tr key={`${row[0] ?? ""}-${i}`}>
            {row.map((cell, j) => (
              <td key={`${cell}-${j}`}>{cell}</td>
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  );
}
