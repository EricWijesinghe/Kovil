import type { Metadata } from "next";
import { InstallButton } from "@/components/InstallButton";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";

type Props = { params: Promise<{ locale: string }> };

const STEPS = ["pwa.install.step1", "pwa.install.step2", "pwa.install.step3"] as const;

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const locale = localeOrNotFound((await params).locale);
  return pageMetadata({
    locale,
    path: "/add-to-home",
    title: t(locale, "pwa.install.title"),
    description: t(locale, "pwa.install.body"),
  });
}

/** Add-to-home screen (C-01): install button where the browser offers it, manual steps everywhere else. */
export default async function AddToHomePage({ params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  return (
    <section className="k-pwa-install">
      <h1>{t(locale, "pwa.install.title")}</h1>
      <p>{t(locale, "pwa.install.body")}</p>
      <ol>
        {STEPS.map((key) => (
          <li key={key}>{t(locale, key)}</li>
        ))}
      </ol>
      <InstallButton label={t(locale, "pwa.install.button")} />
    </section>
  );
}
