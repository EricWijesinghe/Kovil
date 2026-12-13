import { useLocalSearchParams } from "expo-router";
import { useT } from "../../../src/i18n";
import { OrderDetailById } from "../../../src/screens/OrderDetail";
import { SectionScreen } from "../../../src/ui/Gate";

export default function OrderById() {
  const { t } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  return (
    <SectionScreen section="orders" title={t("sec.orders")}>
      <OrderDetailById id={id} />
    </SectionScreen>
  );
}
