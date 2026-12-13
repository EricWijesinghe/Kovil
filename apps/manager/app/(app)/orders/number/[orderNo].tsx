import { useLocalSearchParams } from "expo-router";
import { useT } from "../../../../src/i18n";
import { OrderDetailByNumber } from "../../../../src/screens/OrderDetail";
import { SectionScreen } from "../../../../src/ui/Gate";

export default function OrderByNumber() {
  const { t } = useT();
  const { orderNo } = useLocalSearchParams<{ orderNo: string }>();
  return (
    <SectionScreen section="orders" title={t("sec.orders")}>
      <OrderDetailByNumber orderNo={orderNo} />
    </SectionScreen>
  );
}
