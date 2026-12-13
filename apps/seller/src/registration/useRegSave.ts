import { useQuery } from "@tanstack/react-query";
import { useCallback } from "react";
import { useAuth } from "../auth";
import { getAttributeSchema } from "./registrationApi";
import { useRegistration, type RegDraft } from "./RegistrationContext";
import { saveDraft } from "./submitRegistration";

/** Attribute schema of the picked category (labelling keys and exposure keys), shared by steps 3-6. */
export function useCategorySchema(slug: string) {
  const { session } = useAuth();
  return useQuery({
    queryKey: ["seller", "attribute-schema", slug],
    queryFn: () => getAttributeSchema(session!, slug),
    enabled: session !== null && slug !== "",
  });
}

/**
 * Saves a draft snapshot to the server and records the new id in the registration context. `ready` is
 * false until the category schema has loaded (it decides whether a size chart is sent).
 */
export function useSaveDraft() {
  const { session } = useAuth();
  const { draft, update } = useRegistration();
  const schema = useCategorySchema(draft.basic.categorySlug);
  const specs = schema.data?.attributes;
  const save = useCallback(
    (snapshot: RegDraft): Promise<string> => {
      if (session === null || specs === undefined) return Promise.reject(new Error("registration: not ready"));
      return saveDraft({ session, draft: snapshot, specs, onCreated: (id) => update({ productId: id }) });
    },
    [session, specs, update],
  );
  return { save, ready: session !== null && specs !== undefined, schema };
}
