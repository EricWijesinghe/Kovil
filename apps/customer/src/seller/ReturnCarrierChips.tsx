import { Chip } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../i18n";
import { RETURN_CARRIERS } from "./returns";

/** Courier picker for return and exchange shipments; one chip per accepted carrier code. */
export function ReturnCarrierChips({ selected, onSelect }: { selected: string | null; onSelect: (carrier: string) => void }) {
  const { t } = useT();
  return (
    <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 8 }}>
      {RETURN_CARRIERS.map((carrier) => (
        <Chip key={carrier} label={t(`sellerOps.returns.carrier.${carrier}`)} selected={selected === carrier}
          onPress={() => onSelect(carrier)} />
      ))}
    </View>
  );
}
