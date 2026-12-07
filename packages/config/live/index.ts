export {
  createLiveClient,
  DEFAULT_MAX_STREAM_FAILURES,
  DEFAULT_POLL_MS,
  DEFAULT_STREAM_RETRY_EVERY_POLLS,
} from "./client";
export type {
  EventSourceFactory,
  EventSourceLike,
  LiveAudience,
  LiveClient,
  LiveClientOptions,
  LiveEvent,
  LiveMode,
  PublicConfigDoc,
} from "./client";
export { LiveProvider, useCapabilities, useFlag, useSetting } from "./hooks";
