import { Screen, Txt } from "@kovil/ui";
import { useT } from "../../i18n";
import { RegistrationWizard } from "../registration/RegistrationWizard";

/** Product registration (s-reg-*). Screen caps the width, so the PC frame is the shared one. */
export default function RegisterScreen() {
  const { t } = useT();
  return (
    <Screen>
      <Txt variant="title">{t("seller.reg.title")}</Txt>
      <RegistrationWizard />
    </Screen>
  );
}
