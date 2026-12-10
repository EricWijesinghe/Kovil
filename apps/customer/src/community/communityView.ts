import type { CommunityPost } from "./communityApi";

/** Body as shown: the viewer's translation by default, the author's original when the chip is toggled. */
export function postBodyOf(post: Pick<CommunityPost, "body" | "originalBody">, showOriginal: boolean): string {
  return showOriginal && post.originalBody !== null ? post.originalBody : post.body;
}
