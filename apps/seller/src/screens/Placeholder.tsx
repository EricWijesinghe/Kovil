import { useParams } from "@tanstack/react-router";
import { useT } from "../i18n";
import { PageFrame } from "../ui/PageFrame";

export function PlaceholderScreen() {
  const { t } = useT();
  const { section } = useParams({ from: "/shell/soon/$section" });
  return (
    <PageFrame title={t(`nav.${section}`)}>
      <p className="text-[13px] text-dim">{t("placeholder.title")}</p>
      <p className="text-[13px] text-dim">{t("placeholder.body")}</p>
    </PageFrame>
  );
}
