import { useParams } from "@tanstack/react-router";
import { useT } from "../i18n";

export function PlaceholderScreen() {
  const { t } = useT();
  const { section } = useParams({ from: "/shell/soon/$section" });
  return (
    <section className="flex flex-col gap-2">
      <h1 className="text-2xl font-bold">{t(`nav.${section}`)}</h1>
      <p className="text-sm text-neutral-500">{t("placeholder.title")}</p>
      <p className="text-sm text-neutral-500">{t("placeholder.body")}</p>
    </section>
  );
}
