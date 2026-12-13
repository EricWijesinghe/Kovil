import { useQuery } from "@tanstack/react-query";
import { Navigate } from "@tanstack/react-router";
import { useAuth } from "../../../auth";
import { labellingSpecs } from "../../../registration/exposureRules";
import { getAttributeSchema } from "../../../registration/registrationApi";
import { useRegistration } from "../../../registration/RegistrationContext";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";
import { PageFrame } from "../../../ui/PageFrame";
import { LabellingStep } from "./LabellingStep";
import { MeasureStep } from "./MeasureStep";

/** Step 3 is labelling when the category has labelling attributes (cosmetics), otherwise measurements. The exposure keys every category carries do not count. */
export function StepThreeScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const { draft } = useRegistration();
  const slug = draft.basic.categorySlug;

  const schema = useQuery({
    queryKey: ["seller", "attribute-schema", slug],
    queryFn: () => getAttributeSchema(session!, slug),
    enabled: session !== null && slug !== "",
  });

  if (slug === "") return <Navigate to="/products/new" />;
  if (schema.isError) {
    return (
      <PageFrame title={t("registration.title")}>
        <div role="alert" className="flex items-center gap-3 text-sm text-red-600">
          {t("registration.attributeError")}
          <Button variant="outline" size="sm" onClick={() => void schema.refetch()}>
            {t("common.retry")}
          </Button>
        </div>
      </PageFrame>
    );
  }
  if (schema.isPending) {
    return (
      <PageFrame title={t("registration.title")}>
        <p className="text-sm text-dim">{t("common.loading")}</p>
      </PageFrame>
    );
  }
  const labels = labellingSpecs(schema.data.attributes);
  if (labels.length > 0) return <LabellingStep specs={labels} />;
  return <MeasureStep />;
}
