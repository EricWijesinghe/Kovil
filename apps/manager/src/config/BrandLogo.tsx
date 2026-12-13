import { KovilLogo } from "@kovil/ui";
import type { KovilLogoVariant } from "@kovil/ui";
import { useAppConfig } from "@kovil/config/app-config";
import { Image } from "expo-image";
import { customLogoUrl } from "./appConfig";

/** Bundled wordmark ratio is 200:64; the remote logo only when the developer marked it custom. */
export function BrandLogo({ width = 160, variant }: { readonly width?: number; readonly variant?: KovilLogoVariant }) {
  const config = useAppConfig();
  const url = customLogoUrl(config);
  if (url === null) return <KovilLogo {...(variant === undefined ? {} : { variant })} width={width} />;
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
