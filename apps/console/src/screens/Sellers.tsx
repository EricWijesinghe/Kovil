import { api } from "../api/instance";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import type { KycStatus } from "../api/types";

const KYC_TONE: Record<KycStatus, "neutral" | "success" | "danger" | "saffron" | "teal"> = {
  NONE: "neutral", L1: "teal", PENDING_L2: "saffron", L2_APPROVED: "success", L2_REJECTED: "danger",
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
            <Panel className="flex flex-wrap items-center justify-between gap-2">
              <span className="font-medium">{s.shopName}</span>
              <span className="flex items-center gap-2 text-sm text-white/90">
                {t("cn.kycTitle")}: <Badge label={t(`cn.kyc.${s.kyc}`)} tone={KYC_TONE[s.kyc]} />
              </span>
            </Panel>
          )}
        />
      </>
    )}</Gate>
  );
}
