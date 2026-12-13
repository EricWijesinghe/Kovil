import { Image } from "expo-image";
import { KovilLogo } from "@kovil/ui";
import { useAppConfig } from "@kovil/config/app-config";
import { customLogoUrl } from "./appConfig";

/** Logo at the bundled 200:64 wordmark ratio; the remote logo only when the developer marked it custom. */
export function BrandLogo({ width = 160 }: { readonly width?: number }) {
  const config = useAppConfig();
  const url = customLogoUrl(config);
  if (url === null) return <KovilLogo width={width} />;
  return (
    <Image
      source={{ uri: url }}
      style={{ width, height: width * (64 / 200) }}
      contentFit="contain"
      accessibilityLabel={config.appName}
      accessibilityRole="image"
    />
  );
}
