import { useT } from "../i18n";
import type { FeeChangeNotice } from "./noticesApi";
import { formatFeeBp } from "./noticesRules";

/** 수수료 변경 예고: future fee policies. Empty feed shows the empty copy, not a placeholder. */
export function NoticeList({ notices }: { readonly notices: readonly FeeChangeNotice[] }) {
  const { t } = useT();
  if (notices.length === 0) return <p className="text-sm text-dim">{t("notices.empty")}</p>;

  return (
    <ul className="flex flex-col">
      {notices.map((n) => (
        <li key={`${n.categoryId ?? "all"}-${n.effectiveFrom}`} className="border-b border-[#f4f4f5] py-2.5 text-[13px]">
          <b className="block">
            {t("notices.feeTitle", { date: n.effectiveFrom.slice(0, 10), rate: formatFeeBp(n.rateBp) })}
          </b>
          <small className="block text-[#888888]">
            {n.categoryId === null ? t("notices.feeScopeAll") : t("notices.feeScopeCategory", { id: n.categoryId })}
            {" · "}
            {t("notices.feePgNote", { rate: formatFeeBp(n.pgPassThroughBp) })}
          </small>
        </li>
      ))}
    </ul>
  );
}
