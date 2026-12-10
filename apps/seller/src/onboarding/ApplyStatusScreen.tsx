import type { ReactNode } from "react";
import { Link, Navigate } from "@tanstack/react-router";
import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { Logo } from "../ui/Logo";
import { Panel } from "../ui/Panel";
import { getMyApplication } from "./applicationApi";
import { applicantView } from "./applicationRules";
import { DocumentUploadPanel } from "./DocumentUploadPanel";

/** 신청 완료 · 심사 중 / 반려 / 승인, driven only by the server's application status. */
export function ApplyStatusScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const application = useQuery({
    queryKey: ["seller", "application", session?.me.id],
    queryFn: () => getMyApplication(session!),
    enabled: session !== null,
  });

  if (session === null) return <Navigate to="/login" />;

  const data = application.data;
  if (application.isPending) return <Shell>{t("apply.loading")}</Shell>;
  if (application.isError) {
    return (
      <Shell>
        <p role="alert" className="text-sm text-red-600">
          {t("apply.statusError")}
        </p>
        <Button variant="outline" onClick={() => void application.refetch()}>
          {t("apply.retry")}
        </Button>
      </Shell>
    );
  }
  if (data === undefined) return <Shell>{t("apply.loading")}</Shell>;
  if (data === null) return <Navigate to="/apply" />;

  const view = applicantView(data.status);
  if (view === "rejected") {
    return (
      <Shell>
        <Panel title={t("apply.rejectedTitle")}>
          <p className="text-sm">{data.reviewNote ?? t("apply.rejectedNoReason")}</p>
        </Panel>
        <Link to="/apply" className="inline-flex h-10 items-center justify-center rounded-[10px] bg-ink px-4 text-sm font-bold text-white">
          {t("apply.reapply")}
        </Link>
      </Shell>
    );
  }
  if (view === "approved") {
    return (
      <Shell>
        <Panel title={t("apply.approvedTitle")}>
          <p className="text-sm text-dim">{t("apply.approvedBody")}</p>
        </Panel>
        <Link to="/" className="inline-flex h-10 items-center justify-center rounded-[10px] bg-ink px-4 text-sm font-bold text-white">
          {t("apply.start")}
        </Link>
      </Shell>
    );
  }
  return (
    <Shell>
      <Panel title={t("apply.pendingTitle")}>
        <p className="text-sm text-dim">{t("apply.pendingBody")}</p>
        <dl className="mt-3 grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm">
          <dt className="text-dim">{t("apply.submittedAt")}</dt>
          <dd className="tabular-nums">{data.submittedAt.slice(0, 10)}</dd>
          <dt className="text-dim">{t("apply.applicationId")}</dt>
          <dd className="tabular-nums">{data.id.slice(0, 8)}</dd>
        </dl>
      </Panel>
      <DocumentUploadPanel session={session} />
    </Shell>
  );
}

function Shell({ children }: { readonly children: ReactNode }) {
  return (
    <main className="mx-auto flex min-h-screen max-w-[720px] flex-col gap-4 bg-page px-6 py-10 text-ink">
      <header>
        <Logo />
      </header>
      {children}
    </main>
  );
}
