import { Empty, Failed, GlassCard, Loading, Price, Txt, space, color } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { listDeals, type Deal } from "../api/deals";
import { useT } from "../i18n";
import { Countdown } from "./Countdown";
import { serverOffsetMs } from "./countdown";

type LoadState = { status: "loading" } | { status: "failed" } | { status: "ready"; deals: Deal[]; offsetMs: number };

/** Time deals tab: each live or upcoming deal with its SKUs, deal prices and a countdown. */
export function DealsTab({ token }: { token: string }) {
  const { t } = useT();
  const [state, setState] = useState<LoadState>({ status: "loading" });

  const load = () => {
    setState({ status: "loading" });
    listDeals(token)
      .then((deals) => {
        const offsetMs = deals[0] ? serverOffsetMs(deals[0].serverTime, Date.now()) : 0;
        setState({ status: "ready", deals, offsetMs });
      })
      .catch(() => setState({ status: "failed" }));
  };

  useEffect(() => {
    load();
    // load is recreated each render; it only depends on the token.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  if (state.status === "loading") return <Loading />;
  if (state.status === "failed") return <Failed text={t("timeDeal.loadFailed")} retryLabel={t("timeDeal.retry")} onRetry={load} />;
  if (state.deals.length === 0) return <Empty text={t("timeDeal.empty")} />;

  return (
    <View style={{ gap: space.md }} accessibilityLabel={t("timeDeal.title")}>
      <Txt variant="title">{t("timeDeal.title")}</Txt>
      {state.deals.map((deal) => (
        <GlassCard key={deal.id}>
          <Txt variant="bodyLg">{deal.title}</Txt>
          <Countdown endsAt={deal.endsAt} serverOffsetMs={state.offsetMs} />
          {deal.items.map((item) => (
            <View key={item.skuPublicId} style={{ gap: space.xs, paddingVertical: space.xs }}>
              <Txt variant="body">{item.productTitle}</Txt>
              <Price krw={item.dealPriceKrw} compareAtKrw={item.regularPriceKrw} />
              <Txt variant="caption" tone={item.remaining > 0 ? color.urgency.text : undefined} dim={item.remaining <= 0}>
                {item.remaining > 0 ? t("timeDeal.left", { count: item.remaining }) : t("timeDeal.soldOut")}
              </Txt>
            </View>
          ))}
        </GlassCard>
      ))}
    </View>
  );
}
