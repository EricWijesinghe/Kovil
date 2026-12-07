import { Screen, Txt } from "@kovil/ui";
import { ProductForm } from "../../../src/seller/ProductForm";
import { useT } from "../../../src/i18n";

export default function NewProductScreen() {
  const { t } = useT();
  return (
    <Screen>
      <Txt variant="title">{t("seller.newProduct")}</Txt>
      <ProductForm />
    </Screen>
  );
}
