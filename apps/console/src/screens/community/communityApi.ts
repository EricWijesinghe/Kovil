import { client } from "../../api/instance";
import { createCommunityApi } from "../../api/community";

export const communityApi = createCommunityApi(client);
export const REPORTS_KEY = ["community-reports"];
