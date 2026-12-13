import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { PageFrame } from "../ui/PageFrame";
import { Panel } from "../ui/Panel";
import { getSellerNotices } from "./noticesApi";
import { NoticeList } from "./NoticeList";
import { WarningPanel } from "./WarningPanel";

export function NoticesScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const notices = useQuery({
    queryKey: ["seller", "notices", session?.me.id],
    queryFn: () => getSellerNotices(session!),
    enabled: session !== null,
  });

  return (
    <PageFrame title={t("notices.title")}>
      {notices.isError && (
        <div role="alert" className="mb-3.5 flex items-center gap-3 text-sm text-red-600">
          {t("notices.loadError")}
          <Button variant="outline" size="sm" onClick={() => void notices.refetch()}>
            {t("notices.retry")}
          </Button>
        </div>
      )}
      {notices.isPending && <p className="text-sm text-dim">{t("notices.loading")}</p>}
      {notices.data !== undefined && (
        <div className="grid grid-cols-[repeat(auto-fit,minmax(360px,1fr))] items-start gap-4">
          <Panel title={t("notices.listTitle")}>
            <NoticeList notices={notices.data.feeChanges} />
          </Panel>
          <Panel title={t("notices.warningsTitle")}>
            <WarningPanel data={notices.data} />
          </Panel>
        </div>
      )}
    </PageFrame>
  );
}
