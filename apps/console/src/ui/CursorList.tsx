import { useEffect } from "react";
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
  /** Client-side filter over the loaded pages; applies to rows already fetched. */
  filter?: (item: T) => boolean;
  /** Client-side sort over the loaded pages (applied after filter). */
  sort?: (a: T, b: T) => number;
}

/**
 * Cursor-paginated list (ADR-004: ?cursor=&limit=). When a client filter hides every loaded row,
 * the next page is fetched automatically so matches on later pages are never stranded.
 */
export function CursorList<T>({ queryKey, fetchPage, renderItem, emptyLabel, filter, sort }: Props<T>) {
  const q = useInfiniteQuery({
    queryKey,
    queryFn: ({ pageParam }) => fetchPage(pageParam),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
  });
  const loaded = q.data?.pages.flatMap((p) => p.items) ?? [];
  const filtered = filter ? loaded.filter(filter) : loaded;
  const items = sort ? [...filtered].sort(sort) : filtered;
  const scanning = filter !== undefined && items.length === 0 && q.hasNextPage === true;
  const { fetchNextPage, isFetchingNextPage } = q;
  const pageCount = q.data?.pages.length ?? 0;
  useEffect(() => {
    // Keyed on the loaded page count: each arriving page re-runs the scan once its fetch has settled.
    if (scanning && !isFetchingNextPage) void fetchNextPage();
  }, [scanning, pageCount, isFetchingNextPage, fetchNextPage]);
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  if (scanning) return <Loading label={t("c.loading")} />;
  if (items.length === 0) return <Muted>{emptyLabel}</Muted>;
  return (
    <div className="flex flex-col gap-3">
      {items.map((item, i) => (
        <div key={i}>{renderItem(item)}</div>
      ))}
      {q.hasNextPage ? (
        <Button variant="ghost" disabled={q.isFetchingNextPage} onClick={() => void q.fetchNextPage()}>
          {t("cn.more")}
        </Button>
      ) : null}
    </div>
  );
}
