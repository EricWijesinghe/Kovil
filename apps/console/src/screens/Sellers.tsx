import { Link } from "@tanstack/react-router";
import { api } from "../api/instance";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import type { KycStatus } from "../api/types";

const KYC_TONE: Record<KycStatus, "neutral" | "danger" | "trust"> = {
  NONE: "neutral", L1: "trust", PENDING_L2: "trust", L2_APPROVED: "trust", L2_REJECTED: "danger",
};

export function SellersScreen() {
  return (
    <Gate min="STAFF">{() => (
      <>
        <PageTitle>{t("o.sellers")}</PageTitle>
        <CursorList
          queryKey={["sellers"]}
          fetchPage={(cursor) => api.sellers(cursor)}
          emptyLabel={t("o.queueEmpty")}
          renderItem={(s) => (
            <Link to="/sellers/$id" params={{ id: s.id }} className="block">
              <Panel className="flex flex-wrap items-center justify-between gap-2">
                <span className="font-medium">{s.shopName}</span>
                <span className="flex items-center gap-2 text-sm text-ink">
                  {t("cn.kycTitle")}: <Badge label={t(`cn.kyc.${s.kyc}`)} tone={KYC_TONE[s.kyc]} />
                </span>
              </Panel>
            </Link>
          )}
        />
      </>
    )}</Gate>
  );
}
