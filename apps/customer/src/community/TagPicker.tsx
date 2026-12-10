import { Button, Field, GlassCard, Press, Txt, formatKrw, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { apiRequest } from "../api/client";
import type { ProductSummary } from "../api/types";
import { EMPTY_FILTERS, toQuery } from "../search/searchFilters";
import { useT } from "../i18n";
import { listTagCandidates, type PurchasedProduct } from "./communityApi";
import { toggleTag, MAX_OOTD_TAGS } from "./ootdRules";

/** Confirmed purchases first (they earn points); any other Kovil item can be tagged through search. */
export function TagPicker({ token, selected, onChange }: { token: string; selected: string[]; onChange: (ids: string[]) => void }) {
  const { t } = useT();
  const [bought, setBought] = useState<PurchasedProduct[] | null>(null);
  const [query, setQuery] = useState("");
  const [found, setFound] = useState<ProductSummary[]>([]);
  const [notice, setNotice] = useState<string | null>(null);

  useEffect(() => {
    let live = true;
    listTagCandidates(token)
      .then((items) => { if (live) setBought(items); })
      .catch(() => { if (live) setBought([]); });
    return () => { live = false; };
  }, [token]);

  const pick = (productId: string) => {
    const next = toggleTag(selected, productId);
    if (next.ok) { setNotice(null); onChange(next.tags); }
    else setNotice(t("community.tag.max", { count: MAX_OOTD_TAGS }));
  };

  const search = async () => {
    const q = query.trim();
    if (!q) return setFound([]);
    const page = await apiRequest<{ items: ProductSummary[] }>(`/v1/products?${toQuery({ ...EMPTY_FILTERS, q }, null)}`, { token });
    setFound(page.items);
  };

  return (
    <View style={{ gap: space.sm }}>
      <Txt variant="caption" dim>{t("community.tag.bought")}</Txt>
      {bought?.length === 0 ? <Txt variant="caption" dim>{t("community.tag.none")}</Txt> : null}
      {(bought ?? []).map((p) => (
        <TagRow key={p.productId} title={p.title} subtitle={`${formatKrw(p.priceKrw)} · ${t("community.tag.points")}`} on={selected.includes(p.productId)} onPress={() => pick(p.productId)} />
      ))}
      <Txt variant="caption" dim>{t("community.tag.search")}</Txt>
      <Field placeholder={t("community.tag.searchPlaceholder")} value={query} onChangeText={setQuery} />
      <Button label={t("community.tag.searchAction")} kind="glass" onPress={search} />
      {found.map((p) => (
        <TagRow key={p.id} title={p.title} subtitle={formatKrw(p.priceKrw)} on={selected.includes(p.id)} onPress={() => pick(p.id)} />
      ))}
      {notice ? <Txt variant="caption">{notice}</Txt> : null}
    </View>
  );
}

function TagRow({ title, subtitle, on, onPress }: { title: string; subtitle: string; on: boolean; onPress: () => void }) {
  const { t } = useT();
  return (
    <Press accessibilityLabel={title} accessibilityState={{ selected: on }} onPress={onPress}>
      <GlassCard>
        <Txt variant="bodyLg">{title}</Txt>
        <Txt variant="caption" dim>{subtitle}</Txt>
        <Txt variant="caption">{on ? t("community.tag.remove") : t("community.tag.add")}</Txt>
      </GlassCard>
    </Press>
  );
}
