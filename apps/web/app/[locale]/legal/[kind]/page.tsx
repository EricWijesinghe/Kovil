import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { LEGAL_DOCS, isLegalKind, legalLang, type LegalKind } from "@/content/legal";
import { PostBlocks } from "@/components/PostBlocks";
import { BusinessDetails } from "@/components/BusinessDetails";
import { localeOrNotFound } from "@/lib/route";
import { pageMetadata } from "@/lib/metadata";
import { businessInfo } from "@/lib/legal/business";
import { legalCopy } from "@/lib/legal/copy";

export const revalidate = 3600;

type Props = { params: Promise<{ locale: string; kind: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { locale: raw, kind } = await params;
  const locale = localeOrNotFound(raw);
  if (!isLegalKind(kind)) notFound();
  const lang = legalLang(locale);
  const title = kind === "business" ? legalCopy(lang).navBusiness : LEGAL_DOCS[kind].title[lang];
  return pageMetadata({ locale, path: `/legal/${kind}`, title, description: title });
}

function LegalDocument({ kind, locale }: { kind: Exclude<LegalKind, "business">; locale: string }) {
  const lang = legalLang(locale);
  const doc = LEGAL_DOCS[kind];
  const copy = legalCopy(lang);
  return (
    <article>
      <h1>{doc.title[lang]}</h1>
      <p>
        {copy.version} {doc.version} · {copy.effective} {doc.effectiveDate}
      </p>
      <p>{copy.draftNotice}</p>
      <PostBlocks blocks={doc.blocks[lang]} />
    </article>
  );
}

function BusinessPage({ locale }: { locale: string }) {
  const lang = legalLang(locale);
  const copy = legalCopy(lang);
  return (
    <article>
      <h1>{copy.navBusiness}</h1>
      <BusinessDetails info={businessInfo()} copy={copy} />
      <p>{copy.intermediary}</p>
    </article>
  );
}

export default async function LegalPage({ params }: Props) {
  const { locale: raw, kind } = await params;
  const locale = localeOrNotFound(raw);
  if (!isLegalKind(kind)) notFound();
  return kind === "business" ? <BusinessPage locale={locale} /> : <LegalDocument kind={kind} locale={locale} />;
}
