import { QueryClientProvider } from "@tanstack/react-query";
import { RouterProvider } from "@tanstack/react-router";
import { AppConfigProvider } from "@kovil/config/app-config";
import { appConfigClient } from "./config/appConfig";
import { queryClient, router } from "./router";
import { ToastProvider } from "./ui/Toast";

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AppConfigProvider client={appConfigClient}>
        <ToastProvider>
          <RouterProvider router={router} />
        </ToastProvider>
      </AppConfigProvider>
    </QueryClientProvider>
  );
}
