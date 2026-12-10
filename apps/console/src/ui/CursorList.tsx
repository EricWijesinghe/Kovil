import { useInfiniteQuery, type QueryKey } from "@tanstack/react-query";
import type { ReactNode } from "react";
import type { Page } from "../api/types";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { Button, Failed, Loading, Muted } from "./primitives";

interface Props<T> {
  queryKey: QueryKey;
  fetchPage: (cursor: string | undefined) => Promise<Page<T>>;
  renderItem: (item: T) => ReactNode;
  emptyLabel: string;
  /** Container classes; default is a single column. */
  listClassName?: string;
}

/** Cursor-paginated list (ADR-004: ?cursor=&limit=). */
export function CursorList<T>({ queryKey, fetchPage, renderItem, emptyLabel, listClassName = "flex flex-col gap-3" }: Props<T>) {
  const q = useInfiniteQuery({
    queryKey,
    queryFn: ({ pageParam }) => fetchPage(pageParam),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
  });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const loaded = q.data.pages.flatMap((p) => p.items);
  const more = q.hasNextPage ? (
    <Button variant="ghost" disabled={q.isFetchingNextPage} onClick={() => void q.fetchNextPage()}>
      {t("cn.more")}
    </Button>
  ) : null;
  if (loaded.length === 0) {
    return (
      <div className="flex flex-col gap-3">
        <Muted>{emptyLabel}</Muted>
        {more}
      </div>
    );
  }
  return (
    <div className={listClassName}>
      {loaded.map((item, i) => (
        <div key={i}>{renderItem(item)}</div>
      ))}
      {more}
    </div>
  );
}
