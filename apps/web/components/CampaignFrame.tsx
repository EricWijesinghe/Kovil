// Sandbox: no allow-scripts, no allow-same-origin (ADR-035). Clicks are plain links that navigate the top window on user activation.
const SANDBOX = "allow-popups allow-popups-to-escape-sandbox allow-top-navigation-by-user-activation";

type Source = { src: string; srcDoc?: never } | { srcDoc: string; src?: never };

// Height comes from the template metadata (campaign content), never from the frame; no postMessage bridge.
export function CampaignFrame({ title, height, ...source }: { title: string; height: number } & Source) {
  return (
    <iframe
      src={source.src}
      srcDoc={source.srcDoc}
      title={title}
      sandbox={SANDBOX}
      height={height}
      loading="lazy"
      className="k-frame"
    />
  );
}
