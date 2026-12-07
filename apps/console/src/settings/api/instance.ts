import { client } from "../../api/instance";
import { createSettingsApi } from "./settingsApi";

/** Settings endpoints on the shared HTTP client. Screens import this, never a second client. */
export const settingsApi = createSettingsApi(client);
