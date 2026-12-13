import { useQuery } from "@tanstack/react-query";
import { useNavigate, useParams } from "@tanstack/react-router";
import { useEffect } from "react";
import { useAuth } from "../../../auth";
import { getSellerProduct } from "../../../productApi";
import { listCategoryTree } from "../../../registration/registrationApi";
import { useRegistration } from "../../../registration/RegistrationContext";
import { leafCategories } from "../../../registration/registrationRules";
import { canResume, draftFromProduct } from "../../../registration/resumeRules";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";
import { Panel } from "../../../ui/Panel";
import { RegPage } from "./RegistrationLayout";

/** /products/new/resume/$productId: loads a saved DRAFT into the wizard and continues from step 1. */
export function ResumeDraft() {
  const { t } = useT();
  const { session } = useAuth();
  const navigate = useNavigate();
  const { productId } = useParams({ from: "/shell/registration/products/new/resume/$productId" });
  const { update, sync } = useRegistration();
  const enabled = session !== null;
  const product = useQuery({ queryKey: ["seller", "product", productId], queryFn: () => getSellerProduct(session!, productId), enabled });
  const categories = useQuery({ queryKey: ["seller", "categories", "ko"], queryFn: () => listCategoryTree(session!, "ko"), enabled });
  const resumable = product.data !== undefined && canResume(product.data);

  useEffect(() => {
    if (!resumable || product.data === undefined || categories.data === undefined) return;
    sync.current.id = product.data.id;
    update(draftFromProduct(product.data, leafCategories(categories.data)));
    void navigate({ to: "/products/new", replace: true });
  }, [resumable, product.data, categories.data, sync, update, navigate]);

  const failed = product.isError || categories.isError;
  const notDraft = product.data !== undefined && !resumable;
  return (
    <RegPage step={0}>
      <Panel>
        {failed || notDraft ? (
          <div role="alert" className="flex items-center gap-3 text-sm text-[#D92D20]">
            {t(notDraft ? "registration.resume.notDraft" : "registration.resume.error")}
            <Button variant="outline" size="sm" onClick={() => void navigate({ to: "/products" })}>
              {t("registration.resume.back")}
            </Button>
          </div>
        ) : (
          <p className="text-sm text-dim">{t("registration.resume.loading")}</p>
        )}
      </Panel>
    </RegPage>
  );
}
