import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { acceptSellerTermsConsent, getSellerTermsConsent, type SellerTermsConsent } from "./api";
import { useAuth } from "./auth";
import { isSeller, type SellerSession } from "./session";
import type { ConsentState } from "./termsRules";

const consentKey = (session: SellerSession | null) => ["seller", "terms", "consent", session?.me.id] as const;

/** Only sellers have terms to accept; the query stays disabled for applicants. */
export function useTermsConsent() {
  const { session } = useAuth();
  return useQuery({
    queryKey: consentKey(session),
    queryFn: () => getSellerTermsConsent(session!),
    enabled: session !== null && isSeller(session),
  });
}

/** Maps the query result onto the gate input; pending and not-yet-fetched both count as loading. */
export function toConsentState(query: { readonly isError: boolean; readonly data: SellerTermsConsent | undefined }): ConsentState {
  if (query.isError) return { status: "error" };
  if (query.data === undefined) return { status: "loading" };
  return { status: "ready", accepted: query.data.accepted };
}

/** On success the cached consent flips to accepted; on failure the consent is refetched so a stale version is replaced. */
export function useAcceptTermsConsent() {
  const { session } = useAuth();
  const queryClient = useQueryClient();
  const key = consentKey(session);
  return useMutation({
    mutationFn: (termsVersion: string) => acceptSellerTermsConsent(session!, termsVersion),
    onSuccess: (_result, termsVersion) => {
      queryClient.setQueryData<SellerTermsConsent>(key, { termsVersion, accepted: true });
    },
    onError: () => queryClient.invalidateQueries({ queryKey: key }),
  });
}
