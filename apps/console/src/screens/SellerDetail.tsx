import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useParams } from "@tanstack/react-router";
import { useState } from "react";
import { opsApi, type PenaltyEntry, type SanctionEntry, type SellerQuality, type SellerSanctionKind } from "../api/ops";
import { hasPermission } from "../api/permissions";
import { usePermissions } from "../auth/usePermissions";
import { errorMessage } from "../api/errors";
import { RevealPanel } from "../userLookup/RevealPanel";
import { Gate } from "../ui/Gate";
import { ReasonModal } from "../ui/ReasonModal";
import { Button, Failed, Loading, Muted, Panel, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";
import { isAboveSoldOutLimit, SELLER_SANCTION_KINDS, SOLD_OUT_LIMIT_PERCENT } from "../ops/sellerRules";
import { KycBlock } from "./SellerApplications";

const SELLER_KYC_KEY = "seller-kyc";
const SELLER_SANCTIONS_KEY = "seller-sanctions";

export function SellerDetailScreen() {
  return (
    <Gate min="STAFF">{() => <SellerDetailBody />}</Gate>
  );
}

function SellerDetailBody() {
  const { id = "" } = useParams({ strict: false });
  const q = useQuery({ queryKey: [SELLER_KYC_KEY, id], queryFn: () => opsApi.sellerKyc(id), enabled: id !== "" });
  const perms = usePermissions(true);
  const canSanction = hasPermission(perms.data, "trust:sanction:write");
  if (q.isPending) return <Loading label={t("ops.sellers.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("ops.sellers.retry")} onRetry={() => q.refetch()} />;
  const seller = q.data;
  return (
    <>
      <Link to="/sellers" className="text-sm text-dim hover:text-ink">{t("ops.sellers.back")}</Link>
      <PageTitle>{seller.shopName}</PageTitle>
      <Panel className="flex flex-col gap-3">
        <KycBlock kyc={seller.kyc} />
      </Panel>
      <QualityPanel quality={seller.quality} />
      <Panel className="flex flex-col gap-3">
        <h2 className="font-medium">{t("ops.sellers.contact.title")}</h2>
        <RevealPanel userId={seller.userPublicId} reveal={(reason, headers) => opsApi.revealSellerContact(seller.id, reason, headers)} />
      </Panel>
      <PenaltyPanel penalties={seller.penalties} />
      <SanctionHistory userPublicId={seller.userPublicId} />
      {canSanction ? <SanctionPanel sellerId={seller.id} targetUserId={seller.userPublicId} /> : null}
      {canSanction ? <ExposurePanel sellerId={seller.id} /> : null}
    </>
  );
}

function QualityPanel({ quality }: { quality: SellerQuality }) {
  const over = isAboveSoldOutLimit(quality.soldOutRatePercent);
  return (
    <Panel className="flex flex-col gap-2">
      <h2 className="font-medium">{t("ops.sellers.quality.title")}</h2>
      <dl className="grid grid-cols-[auto_1fr] gap-x-3 gap-y-1 text-sm">
        <dt className="text-dim">{t("ops.sellers.quality.orders")}</dt>
        <dd className="tabular-nums">{quality.orders}</dd>
        <dt className="text-dim">{t("ops.sellers.quality.soldOut")}</dt>
        <dd className="tabular-nums">{quality.soldOutCancels}</dd>
        <dt className="text-dim">{t("ops.sellers.quality.rate")}</dt>
        <dd className={`tabular-nums ${over ? "text-danger" : ""}`}>{quality.soldOutRatePercent.toFixed(1)}%</dd>
      </dl>
      {over ? <p role="alert" className="text-sm text-danger">{t("ops.sellers.quality.overLimit", { limit: SOLD_OUT_LIMIT_PERCENT })}</p> : null}
    </Panel>
  );
}

function PenaltyPanel({ penalties }: { penalties: PenaltyEntry[] }) {
  return (
    <Panel className="flex flex-col gap-2">
      <h2 className="font-medium">{t("ops.sellers.penalties.title")}</h2>
      {penalties.length === 0 ? <Muted>{t("ops.sellers.penalties.empty")}</Muted> : null}
      <ul className="flex flex-col gap-1 text-sm">
        {penalties.map((p) => (
          <li key={`${p.kind}-${p.createdAt}`}>
            <span className="font-medium">{t(`ops.sellers.penalties.kind.${p.kind}`)}</span>{" "}
            <time dateTime={p.createdAt} className="tabular-nums text-dim">{new Date(p.createdAt).toLocaleDateString()}</time>
            {p.reason ? <span className="text-dim"> · {p.reason}</span> : null}
            {p.expiresAt ? <span className="text-dim"> · {t("ops.sellers.penalties.until", { date: new Date(p.expiresAt).toLocaleDateString() })}</span> : null}
          </li>
        ))}
      </ul>
    </Panel>
  );
}

function SanctionHistory({ userPublicId }: { userPublicId: string }) {
  const q = useQuery({ queryKey: [SELLER_SANCTIONS_KEY, userPublicId], queryFn: () => opsApi.sellerSanctions(userPublicId) });
  if (q.isPending) return <Loading label={t("ops.sellers.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("ops.sellers.retry")} onRetry={() => q.refetch()} />;
  return <SanctionList entries={q.data} />;
}

function SanctionList({ entries }: { entries: SanctionEntry[] }) {
  return (
    <Panel className="flex flex-col gap-2">
      <h2 className="font-medium">{t("ops.sellers.sanctions.title")}</h2>
      {entries.length === 0 ? <Muted>{t("ops.sellers.sanctions.empty")}</Muted> : null}
      <ul className="flex flex-col gap-1 text-sm">
        {entries.map((s) => (
          <li key={s.id}>
            <span className="font-medium">{t(`ops.sellers.kind.${s.kind}`)}</span>{" "}
            <span className="text-dim">{t(`ops.sellers.sanctions.status.${s.status}`)}</span>{" "}
            <time dateTime={s.startsAt} className="tabular-nums text-dim">{new Date(s.startsAt).toLocaleDateString()}</time>
          </li>
        ))}
      </ul>
    </Panel>
  );
}

/** Warn, restrict selling, or suspend the account. Issuing opens a red confirm with a required reason. */
function SanctionPanel({ sellerId, targetUserId }: { sellerId: string; targetUserId: string }) {
  const qc = useQueryClient();
  const [kind, setKind] = useState<SellerSanctionKind>("WARN");
  const [confirming, setConfirming] = useState(false);
  const m = useMutation({
    mutationFn: (reason: string) => opsApi.issueSellerSanction({ subjectType: "USER", targetPublicId: targetUserId, kind, reason }),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: [SELLER_SANCTIONS_KEY] });
      void qc.invalidateQueries({ queryKey: [SELLER_KYC_KEY, sellerId] });
    },
  });
  return (
    <Panel className="flex flex-col gap-3">
      <h2 className="font-medium">{t("ops.sellers.sanction.title")}</h2>
      <fieldset className="flex flex-wrap gap-2">
        <legend className="text-sm text-dim">{t("ops.sellers.kindLabel")}</legend>
        {SELLER_SANCTION_KINDS.map((k) => (
          <label key={k} className="flex items-center gap-1 text-sm">
            <input type="radio" name="sanction-kind" value={k} checked={kind === k} onChange={() => setKind(k)} />
            {t(`ops.sellers.kind.${k}`)}
          </label>
        ))}
      </fieldset>
      {m.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(m.error)}</p> : null}
      {m.isSuccess ? <Muted>{t("ops.sellers.sanction.done")}</Muted> : null}
      <div>
        <Button variant="danger" disabled={m.isPending} onClick={() => setConfirming(true)}>
          {t("ops.sellers.sanction.confirm")}
        </Button>
      </div>
      {confirming ? (
        <ReasonModal
          title={t("ops.sellers.sanction.confirmTitle")}
          body={t("ops.sellers.sanction.confirmBody", { kind: t(`ops.sellers.kind.${kind}`) })}
          confirmLabel={t("ops.sellers.sanction.confirm")}
          onConfirm={(reason) => {
            setConfirming(false);
            m.mutate(reason);
          }}
          onCancel={() => setConfirming(false)}
        />
      ) : null}
    </Panel>
  );
}

/** Exposure limit: blocks new product exposure for the penalty window; needs a reason. */
function ExposurePanel({ sellerId }: { sellerId: string }) {
  const qc = useQueryClient();
  const [confirming, setConfirming] = useState(false);
  const m = useMutation({
    mutationFn: (reason: string) => opsApi.exposureBlock(sellerId, reason),
    onSuccess: () => void qc.invalidateQueries({ queryKey: [SELLER_KYC_KEY, sellerId] }),
  });
  return (
    <Panel className="flex flex-col gap-3">
      <h2 className="font-medium">{t("ops.sellers.exposure.title")}</h2>
      <Muted>{t("ops.sellers.exposure.body")}</Muted>
      {m.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(m.error)}</p> : null}
      {m.isSuccess ? <Muted>{t("ops.sellers.exposure.done")}</Muted> : null}
      <div>
        <Button variant="danger" disabled={m.isPending} onClick={() => setConfirming(true)}>{t("ops.sellers.exposure.confirm")}</Button>
      </div>
      {confirming ? (
        <ReasonModal
          title={t("ops.sellers.exposure.confirmTitle")}
          body={t("ops.sellers.exposure.confirmBody")}
          confirmLabel={t("ops.sellers.exposure.confirm")}
          onConfirm={(reason) => {
            setConfirming(false);
            m.mutate(reason);
          }}
          onCancel={() => setConfirming(false)}
        />
      ) : null}
    </Panel>
  );
}
