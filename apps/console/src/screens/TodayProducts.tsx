import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { api } from "../api/instance";
import { ReportedProductsTab, reportedProductsQuery } from "../trust/ReportedProductsTab";
import { groupOpenProductReports } from "../trust/trustRules";
import type { ReviewItem, SizeReference } from "../api/types";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { DeleteProductButton } from "../ops/DeleteProductButton";
import { Badge, PageTitle, Panel, TabBar } from "../ui/primitives";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";
import { isIsoDay, seoulToday } from "../ops/todayRules";

type TodayTab = "registered" | "edited" | "reported";
const TODAY_TABS: TodayTab[] = ["registered", "edited", "reported"];

/** Products registered (or edited) on one Seoul day. Prototype a-today: tabs, date picker, card grid with size conversions and delete. */
export function TodayProductsScreen() {
  return <Gate min="STAFF">{() => <TodayProducts />}</Gate>;
}

/** Tab counts: registered and edited for the picked Seoul day (same window as the list), and open product reports. */
function useTabCounts(day: string): Partial<Record<TodayTab, number | undefined>> {
  const counts = useQuery({ queryKey: ["products-review-counts", day], queryFn: () => api.reviewCounts(day) });
  const reported = useQuery(reportedProductsQuery);
  return {
    registered: counts.data?.registered,
    edited: counts.data?.edited,
    reported: reported.data ? groupOpenProductReports(reported.data).length : undefined,
  };
}

function TodayProducts() {
  const [day, setDay] = useState(() => seoulToday());
  const [tab, setTab] = useState<TodayTab>("registered");
  const counts = useTabCounts(day);
  return (
    <>
      <PageTitle>{t("today.title")}</PageTitle>
      <TabBar
        label={t("today.title")}
        value={tab}
        onChange={setTab}
        items={TODAY_TABS.map((k) => {
          const label = k === "reported" ? t("review.tabReported") : t(`today.tab.${k}`);
          const count = counts[k];
          return { key: k, text: count === undefined ? label : `${label} ${count}` };
        })}
      />
      {tab === "reported" ? <ReportedProductsTab /> : <TodayList day={day} setDay={setDay} tab={tab} />}
    </>
  );
}

function TodayList({ day, setDay, tab }: { day: string; setDay: (day: string) => void; tab: "registered" | "edited" }) {
  return (
    <>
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
        key={`${tab}:${day}`}
        queryKey={["products-registered", day, tab]}
        fetchPage={(cursor) => api.reviewQueue(cursor, day, tab === "edited")}
        emptyLabel={t("today.empty")}
        listClassName="grid gap-3 sm:grid-cols-2 xl:grid-cols-3"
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
    <Panel className="flex h-full flex-col gap-3">
      <Link to="/review/$id" params={{ id: item.id }} className="flex flex-col gap-2">
        <span className="block aspect-[3/4] w-full overflow-hidden rounded-lg bg-black/[0.05]">
          {item.thumbnailUrl ? <img src={item.thumbnailUrl} alt="" className="size-full object-cover" /> : null}
        </span>
        <span className="font-medium">{item.title}</span>
        <span className="text-sm text-dim">{item.shopName}</span>
      </Link>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="tabular-nums text-action-text">{formatKrw(item.priceKrw)}</span>
        <Badge label={t(`st.${item.status}`)} />
      </div>
      {item.sizeConversions.length > 0 ? (
        <ul className="flex flex-wrap gap-2 text-xs text-dim tabular-nums">
          {item.sizeConversions.map((s) => (
            <li key={s.kr}>{sizeLine(s)}</li>
          ))}
        </ul>
      ) : null}
      {item.status !== "TAKEN_DOWN" ? <DeleteProductButton productId={item.id} title={item.title} seller={item.shopName} /> : null}
    </Panel>
  );
}
