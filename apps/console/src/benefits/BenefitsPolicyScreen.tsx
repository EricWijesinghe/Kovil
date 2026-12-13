import { useQuery } from "@tanstack/react-query";
import { CategoryScreen } from "../settings/screens/CategoryScreen";
import { BENEFITS_QUERY_KEY, fetchBenefitsSummary } from "./api";
import { BenefitsStatLine } from "./BenefitsStatLine";

/** Benefits policy (관-02): settings-backed coupon and points rules, plus this month's cost line. */
export function BenefitsPolicyScreen() {
  const q = useQuery({ queryKey: BENEFITS_QUERY_KEY, queryFn: fetchBenefitsSummary, retry: false });
  return (
    <>
      {q.data ? <BenefitsStatLine summary={q.data} /> : null}
      <CategoryScreen group="benefits" />
    </>
  );
}
