import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { api } from "../api/instance";
import type { ReviewItem, SizeReference } from "../api/types";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";
import { isIsoDay, seoulToday } from "../ops/todayRules";

/** Products registered on one Seoul day. Defaults to today; each card shows the size conversion. */
export function TodayProductsScreen() {
  return <Gate min="STAFF">{() => <TodayProducts />}</Gate>;
}

function TodayProducts() {
  const [day, setDay] = useState(() => seoulToday());
  return (
    <>
      <PageTitle>{t("today.title")}</PageTitle>
      <div className="mb-4 flex flex-wrap items-center gap-3 text-sm">
        <label className="flex items-center gap-2">
          {t("today.dateLabel")}
          <input
            type="date"
            aria-label={t("today.dateLabel")}
            value={day}
            max={seoulToday()}
            onChange={(e) => {
              if (isIsoDay(e.target.value)) setDay(e.target.value);
            }}
            className="rounded bg-black/[0.05] p-2"
          />
        </label>
        <button type="button" className="text-action-text underline" onClick={() => setDay(seoulToday())}>
          {t("today.jumpToday")}
        </button>
      </div>
      <CursorList
        key={day}
        queryKey={["products-registered", day]}
        fetchPage={(cursor) => api.registeredProducts(day, cursor)}
        emptyLabel={t("today.empty")}
        renderItem={(item) => <TodayCard item={item} />}
      />
    </>
  );
}

function sizeLine(size: SizeReference): string {
  return t("today.sizeLine", { kr: size.kr, us: size.us, eu: size.eu, uk: size.uk, jp: size.jp });
}

function TodayCard({ item }: { item: ReviewItem }) {
  return (
    <Link to="/review/$id" params={{ id: item.id }} className="block">
      <Panel className="flex flex-col gap-2">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span>
            <span className="font-medium">{item.title}</span>{" "}
            <span className="text-sm text-dim">{item.shopName}</span>
          </span>
          <span className="flex items-center gap-3">
            <span className="tabular-nums text-action-text">{formatKrw(item.priceKrw)}</span>
            <Badge label={t(`st.${item.status}`)} />
          </span>
        </div>
        {item.sizeConversions.length > 0 ? (
          <ul className="flex flex-wrap gap-2 text-xs text-dim tabular-nums">
            {item.sizeConversions.map((s) => (
              <li key={s.kr}>{sizeLine(s)}</li>
            ))}
          </ul>
        ) : null}
      </Panel>
    </Link>
  );
}
