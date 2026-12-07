import { client } from "../api/instance";

export interface DashboardLayout {
  widgetIds: string[];
}

/** The caller's own widget order (control center spec 4.8). Server validates ids. */
export const dashboardLayoutApi = {
  get: () => client.get<DashboardLayout>("/v1/me/dashboard/layout"),
  save: (widgetIds: readonly string[]) => client.send<DashboardLayout>("PUT", "/v1/me/dashboard/layout", { widgetIds: [...widgetIds] }),
};
