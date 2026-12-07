import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useNavigate, useParams } from "@tanstack/react-router";
import { useState } from "react";
import { cmsApi } from "../../api/growthInstance";
import { errorMessage } from "../../api/errors";
import type { ContentKind, ContentStatus, PageItem } from "../../api/cms";
import { Gate } from "../../ui/Gate";
import { Button, Failed, Loading, PageTitle, Panel } from "../../ui/primitives";
import { t } from "../../i18n/useT";
import { BlockPreview } from "../../growth/BlockPreview";
import { PageForm } from "../../growth/PageForm";
import { REQUIRED_LOCALES, EMPTY_PAGE_INPUT, inputToRequest, pageToInput, textToBlocks, type PageInput } from "../../growth/cmsRules";
import { Select } from "../../growth/Select";

const STATUSES: ContentStatus[] = ["DRAFT", "PUBLISHED", "ARCHIVED"];

export function CmsPageEditorScreen() {
  return <Gate min="STAFF">{() => <PageEditorLoader />}</Gate>;
}

function PageEditorLoader() {
  const { id = "new" } = useParams({ strict: false });
  const isNew = id === "new";
  const page = useQuery({ queryKey: ["cms", "page", id], queryFn: () => cmsApi.page(id), enabled: !isNew });
  if (!isNew && page.isPending) return <Loading label={t("c.loading")} />;
  if (!isNew && page.isError) return <Failed message={errorMessage(page.error)} retryLabel={t("c.retry")} onRetry={() => void page.refetch()} />;
  return <PageEditor id={id} initial={isNew ? undefined : page.data} />;
}

function PageEditor({ id, initial }: { id: string; initial?: PageItem | undefined }) {
  const isNew = id === "new";
  const navigate = useNavigate();
  const qc = useQueryClient();
  const [kind, setKind] = useState<ContentKind>(initial?.kind ?? "blog");
  const [input, setInput] = useState<PageInput>(initial ? pageToInput(initial) : EMPTY_PAGE_INPUT);
  const save = useMutation({
    mutationFn: async () => {
      const body = inputToRequest(input, kind);
      if (isNew) return (await cmsApi.createPage(body)).id;
      await cmsApi.updatePage(id, body);
      return id;
    },
    onSuccess: async (savedId) => {
      await qc.invalidateQueries({ queryKey: ["cms"] });
      if (isNew) await navigate({ to: "/cms/pages/$id", params: { id: savedId } });
    },
  });
  return (
    <>
      <PageTitle>{isNew ? t("gr.cms.new") : input.titles.en || id}</PageTitle>
      {!isNew ? <StatusControl id={id} current={initial?.status ?? "DRAFT"} /> : null}
      <div className="grid gap-4 lg:grid-cols-2">
        <PageForm kind={kind} onKindChange={setKind} input={input} onChange={setInput}
          onSave={() => save.mutate()} saving={save.isPending} error={save.isError ? errorMessage(save.error) : undefined} />
        <PreviewPanel input={input} />
      </div>
    </>
  );
}

function StatusControl({ id, current }: { id: string; current: ContentStatus }) {
  const qc = useQueryClient();
  const m = useMutation({
    mutationFn: (status: ContentStatus) => cmsApi.setPageStatus(id, status),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["cms"] }),
  });
  return (
    <Panel className="mb-4">
      <div className="flex flex-wrap gap-2" role="group" aria-label={t("gr.cms.status")}>
        {STATUSES.map((s) => (
          <Button key={s} variant="ghost" disabled={m.isPending || s === current} onClick={() => m.mutate(s)}>
            {t(`gr.status.${s}`)}
          </Button>
        ))}
      </div>
      {m.isError ? <p role="alert" className="mt-2 text-sm text-danger">{errorMessage(m.error)}</p> : null}
    </Panel>
  );
}

function PreviewPanel({ input }: { input: PageInput }) {
  const [loc, setLoc] = useState<string>("en");
  const locales = REQUIRED_LOCALES as readonly string[];
  return (
    <Panel>
      <div className="mb-3 flex flex-wrap items-end justify-between gap-2">
        <h2 className="font-semibold">{t("gr.cms.preview")}</h2>
        <Select label={t("gr.cms.previewLocale")} value={loc} options={locales.map((l): [string, string] => [l, l])} onChange={setLoc} />
      </div>
      <h3 className="mb-3 text-xl font-bold">{input.titles[loc] ?? ""}</h3>
      <BlockPreview blocks={textToBlocks(input.bodies[loc] ?? "")} />
    </Panel>
  );
}
