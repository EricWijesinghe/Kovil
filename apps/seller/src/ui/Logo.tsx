import { useAppConfig } from "@kovil/config/app-config";
import { customLogoUrl } from "../appConfig";

/** Kovil wordmark, prototype `.logo` (app.css:11-13). `onDark` turns STYLE white for the black sidebar. */
export function Logo({ onDark = false }: { readonly onDark?: boolean }) {
  const config = useAppConfig();
  const url = customLogoUrl(config);
  if (url !== null) {
    return <img src={url} alt={config.appName} className="block h-auto max-h-9 max-w-[160px] object-contain" />;
  }
  return (
    <div className="inline-block text-center leading-none">
      <b className="block font-(family-name:--font-wordmark) text-[22px] font-extrabold tracking-[-0.8px] text-brand">kovil</b>
      <i
        className={`mt-0.5 block pl-1 font-(family-name:--font-wordmark-sub) text-[6.5px] font-black not-italic tracking-[4px] ${onDark ? "text-white" : "text-ink"}`}
      >
        STYLE
      </i>
    </div>
  );
}
