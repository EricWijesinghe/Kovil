import { useState } from "react";
import { useT } from "../i18n";
import type { SellerSession } from "../session";
import { Panel } from "../ui/Panel";
import { DocumentSlot } from "./DocumentSlot";
import { DOC_TYPES, missingDocTypes, type DocType } from "./documentRules";

/**
 * 입점 서류 step on the applicant's status screen. Only the uploads made in this session are known: the
 * application view does not expose attached documents, so a reload shows the slots empty again.
 */
export function DocumentUploadPanel({ session }: { readonly session: SellerSession }) {
  const { t } = useT();
  const [attached, setAttached] = useState<readonly DocType[]>([]);
  const remaining = missingDocTypes(attached);

  const markAttached = (docType: DocType) =>
    setAttached((prev) => (prev.includes(docType) ? prev : [...prev, docType]));

  return (
    <Panel title={t("apply.documents.title")}>
      <p className="text-sm text-dim">{t("apply.documents.body")}</p>
      <div className="mt-3 flex flex-col gap-3">
        {DOC_TYPES.map((docType) => (
          <DocumentSlot key={docType} session={session} docType={docType} onAttached={markAttached} />
        ))}
      </div>
      <p className="mt-3 text-sm">
        {remaining.length === 0 ? t("apply.documents.complete") : t("apply.documents.remaining", { count: remaining.length })}
      </p>
    </Panel>
  );
}
