import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { RouterProvider } from "@tanstack/react-router";
import { AppConfigProvider } from "@kovil/config/app-config";
import { AuthProvider } from "./auth";
import { createSellerAppConfig } from "./appConfig";
import { API_BASE } from "./config";
import { LocaleProvider } from "./i18n";
import { router } from "./router";

const queryClient = new QueryClient({ defaultOptions: { queries: { retry: 1, refetchOnWindowFocus: false } } });
const appConfig = createSellerAppConfig(API_BASE);

export default function App() {
  return (
    <AppConfigProvider client={appConfig}>
      <QueryClientProvider client={queryClient}>
        <LocaleProvider>
          <AuthProvider>
            <RouterProvider router={router} />
          </AuthProvider>
        </LocaleProvider>
      </QueryClientProvider>
    </AppConfigProvider>
  );
}
