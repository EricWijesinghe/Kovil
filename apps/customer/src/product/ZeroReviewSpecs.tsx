import { Txt, color, radius, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { getProductReviewSummary } from "../api/reviews";
import type { SizeRow } from "../api/types";
import { SizeChart } from "../components/SizeChart";
import { useT } from "../i18n";
import { hasMeasurements } from "./measurements";

/** Measurements and model info, high on the page while the product has no reviews to lean on (고-11). */
export function ZeroReviewSpecs({ productId, locale, sizeChart, modelInfo }: {
  productId: string; locale: string; sizeChart: readonly SizeRow[]; modelInfo: string | undefined;
}) {
  const { t } = useT();
  const [count, setCount] = useState<number | undefined>(undefined);

  useEffect(() => {
    let live = true;
    getProductReviewSummary(productId, locale)
      .then((s) => { if (live) setCount(s.count); })
      .catch(() => {
        // shortcut: on failure the block stays hidden rather than guessing that there are no reviews.
      });
    return () => { live = false; };
  }, [productId, locale]);

  const measured = hasMeasurements(sizeChart);
  if (count !== 0 || (!measured && !modelInfo)) return null;
  return (
    <View style={styles.box}>
      <Txt variant="caption" dim>{t("shop.specsTitle")}</Txt>
      {modelInfo ? <Txt variant="body">{modelInfo}</Txt> : null}
      {measured ? <SizeChart rows={sizeChart} /> : <Txt variant="caption" faint>{t("shop.sizeBasisImages")}</Txt>}
    </View>
  );
}

const styles = StyleSheet.create({
  box: { padding: space.md, gap: space.sm, borderRadius: radius.md, borderWidth: StyleSheet.hairlineWidth, borderColor: color.line },
});
