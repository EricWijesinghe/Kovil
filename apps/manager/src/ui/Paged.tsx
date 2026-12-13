import { space } from "@kovil/ui";
import { useInfiniteQuery, type QueryKey } from "@tanstack/react-query";
import type { ReactNode } from "react";
import { View } from "react-native";
import type { Page } from "../api/ops";
import { useT } from "../i18n";
import { AButton } from "./Kit";
import { Empty, ErrorBox, Loading } from "./States";

/** Cursor-paged list (`Page<T>`): first page on mount, "load more" while the server returns a next cursor. */
export function usePaged<T>(key: QueryKey, fetchPage: (cursor?: string) => Promise<Page<T>>, enabled = true) {
  return useInfiniteQuery({
    queryKey: key,
    queryFn: ({ pageParam }) => fetchPage(pageParam),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
    enabled,
  });
}

export function Paged<T>({
  q,
  filter,
  render,
}: {
  q: ReturnType<typeof usePaged<T>>;
  filter?: (item: T) => boolean;
  render: (item: T) => ReactNode;
}) {
  const { t } = useT();
  if (q.isPending) return <Loading />;
  // A failed "load more" keeps the pages already shown; only a failed first page replaces the list.
  if (q.data === undefined) return <ErrorBox error={q.error} onRetry={() => void q.refetch()} />;
  const items = q.data.pages.flatMap((p) => p.items).filter(filter ?? (() => true));
  return (
    <>
      {items.length === 0 && !q.hasNextPage ? <Empty /> : items.map(render)}
      {q.isFetchNextPageError ? <ErrorBox error={q.error} onRetry={() => void q.fetchNextPage()} /> : null}
      {q.hasNextPage ? (
        <View style={{ padding: space.lg }}>
          <AButton
            kind="o"
            small
            label={t("c.more")}
            busy={q.isFetchingNextPage}
            onPress={() => void q.fetchNextPage()}
          />
        </View>
      ) : null}
    </>
  );
}
