import type { PostKind } from "./communityApi";

/** The server requires a photo on every OOTD; questions may carry one. */
export const photoMissing = (kind: PostKind, photoId: string | null): boolean => kind === "OOTD" && !photoId;

/** Questions read "Post question"; OOTD keeps the plain "Post" label. */
export const submitLabelKey = (kind: PostKind): string => (kind === "QUESTION" ? "community.write.submitQuestion" : "community.write.submit");

/** My-posts filter chip to the server's kind filter; "all" sends no filter. */
export type MyPostsFilter = "all" | "ootd" | "questions";
export const kindForFilter = (filter: MyPostsFilter): PostKind | null => (filter === "ootd" ? "OOTD" : filter === "questions" ? "QUESTION" : null);
