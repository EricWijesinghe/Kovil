import type { BusinessInfo } from "@/lib/legal/business";
import type { LegalCopy } from "@/lib/legal/copy";

/** Seller-of-record block (E-Commerce Act art. 20). Shared by the footer and the business-info page. */
export function BusinessDetails({ info, copy }: { info: BusinessInfo; copy: LegalCopy }) {
  const rows: [string, string][] = [
    [copy.name, info.name],
    [copy.representative, info.representative],
    [copy.registrationNo, info.registrationNo],
    [copy.mailOrderNo, info.mailOrderNo],
    [copy.address, info.address],
    [copy.cs, `${info.csPhone} · ${info.csEmail}`],
    [copy.hosting, info.hosting],
  ];
  return (
    <dl className="k-business">
      {rows.map(([label, value]) => (
        <div key={label}>
          <dt>{label}</dt>
          <dd>{value}</dd>
        </div>
      ))}
    </dl>
  );
}
