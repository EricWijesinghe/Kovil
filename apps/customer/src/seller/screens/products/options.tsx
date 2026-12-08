import { Chip, Failed, GlassCard, ListSkeleton, Screen, Txt } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { getSellerProductOptions, setSellerOptionStock, type SellerOption, type SellerProductOptions } from "../../../api/sellerMobile";
import { USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { isSoldOut, stockForToggle } from "../../soldOut";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; product: SellerProductOptions };

/** Option list with On sale / Sold out toggles per size and colour (per-option stock, S2-17). */
export default function ProductOptionsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { id = "" } = useLocalSearchParams<{ id?: string }>();
  const [state, setState] = useState<State>({ status: "loading" });
  const [pending, setPending] = useState<string | null>(null);

  const load = () => {
    if (!token || USE_MOCK) return;
    setState({ status: "loading" });
    getSellerProductOptions(token, id)
      .then((product) => setState({ status: "ready", product }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, id]);

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("soldOut.errorLoad")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;

  const setSoldOut = async (option: SellerOption, soldOut: boolean) => {
    if (!token) return;
    setPending(option.id);
    try {
      const product = await setSellerOptionStock(token, id, option.id, stockForToggle(soldOut));
      setState({ status: "ready", product });
    } catch {
      setState({ status: "error" });
    } finally {
      setPending(null);
    }
  };

  return (
    <Screen>
      <Txt variant="title">{state.product.title}</Txt>
      {state.product.variants.map((option) => {
        const soldOut = isSoldOut(option.stock);
        return (
          <GlassCard key={option.id}>
            <Txt>{option.size} / {option.color}</Txt>
            <View style={{ flexDirection: "row", gap: 8 }}>
              <Chip label={t("soldOut.onSale")} selected={!soldOut} onPress={() => pending === null && void setSoldOut(option, false)} />
              <Chip label={t("soldOut.soldOut")} selected={soldOut} onPress={() => pending === null && void setSoldOut(option, true)} />
            </View>
          </GlassCard>
        );
      })}
    </Screen>
  );
}
