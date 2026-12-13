import { useMutation, useQueryClient, type QueryKey } from "@tanstack/react-query";

/** A mutation that refreshes the given queries on success. Errors are left to the caller's UI. */
export function useAction<A extends unknown[], R>(fn: (...args: A) => Promise<R>, invalidate: QueryKey[]) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (args: A) => fn(...args),
    onSuccess: async () => {
      await Promise.all(invalidate.map((queryKey) => qc.invalidateQueries({ queryKey })));
    },
  });
}
