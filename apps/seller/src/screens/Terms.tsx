import { useState } from "react";
import { Navigate, useNavigate } from "@tanstack/react-router";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { isSeller } from "../session";
import { useQuery } from "@tanstack/react-query";
import { listSellerLegalDocuments } from "../api";
import {
  EMPTY_CHECKS,
  TERMS_ROWS,
  consentDraft,
  documentForRow,
  requiredChecked,
  toggleCheck,
  type TermsChecks,
} from "../termsRules";
import { useAcceptTermsConsent, useTermsConsent } from "../useTermsConsent";
import { Button } from "../ui/Button";
import { Logo } from "../ui/Logo";
import { TermsRow, TermsStatus } from "./TermsParts";

/** Prototype s-approved: outside the seller shell, reached by the gate before any other seller screen. */
export function TermsScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const navigate = useNavigate();
  const consent = useTermsConsent();
  const accept = useAcceptTermsConsent();
  const [checks, setChecks] = useState<TermsChecks>(EMPTY_CHECKS);
  const documents = useQuery({ queryKey: ["legal", "seller"], queryFn: listSellerLegalDocuments, staleTime: 10 * 60_000 });

  if (session === null || !isSeller(session)) return <Navigate to="/login" />;
  if (consent.isError) {
    return <TermsStatus message={t("terms.loadError")} action={{ label: t("terms.retry"), onClick: () => void consent.refetch() }} />;
  }
  if (consent.data === undefined) return <TermsStatus message={t("terms.loading")} />;
  const { termsVersion, accepted } = consent.data;

  const goHome = () => void navigate({ to: "/" });
  if (accepted) {
    return <TermsStatus message={t("terms.alreadyAccepted")} action={{ label: t("terms.goToday"), onClick: goHome }} />;
  }

  const ready = requiredChecked(checks);
  const onStart = () => accept.mutate(consentDraft(termsVersion, checks), { onSuccess: goHome });

  return (
    <div className="flex min-h-screen items-center justify-center bg-white p-8">
      <div className="flex w-[560px] flex-col gap-4">
        <Logo />
        <h1 className="m-0 text-xl font-bold">{t("terms.title")}</h1>
        <p className="m-0 text-[13px] text-dim">{t("terms.subtitle")}</p>
        <div className="rounded-xl border border-[#eeeeee] bg-white px-4">
          {TERMS_ROWS.map((row) => (
            <TermsRow
              key={row.key}
              label={t(`terms.rows.${row.key}`)}
              checked={checks[row.key]}
              viewLabel={t("terms.viewTerms")}
              document={documentForRow(documents.data, row.key)}
              onToggle={() => setChecks((current) => toggleCheck(current, row.key))}
            />
          ))}
        </div>
        {documents.data !== undefined && TERMS_ROWS.every((row) => documentForRow(documents.data, row.key) === null) && (
          <p className="m-0 text-xs text-dim">{t("terms.viewUnavailable")}</p>
        )}
        {accept.isError && (
          <p role="alert" className="m-0 text-sm text-red-600">
            {t("terms.saveError")}
          </p>
        )}
        {!ready && <p className="m-0 text-xs text-dim">{t("terms.requiredHint")}</p>}
        <Button size="block" disabled={!ready || accept.isPending} onClick={onStart}>
          {t("terms.start")}
        </Button>
      </div>
    </div>
  );
}
