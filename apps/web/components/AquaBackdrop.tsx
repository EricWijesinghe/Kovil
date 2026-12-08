/** Fixed sky-wash backdrop with four drifting blobs (CSS only, see .k-aqua in globals.css). Server-rendered, no JS. */
export function AquaBackdrop() {
  return (
    <div className="k-aqua" aria-hidden="true">
      <span className="k-aqua-blob" />
      <span className="k-aqua-blob" />
      <span className="k-aqua-blob" />
      <span className="k-aqua-blob" />
    </div>
  );
}

/**
 * Water displacement filter referenced by `.k-card:hover .k-card-media`. Turbulence drifts while hovered,
 * so the image ripples like a liquid surface. Chromium/Blink renders it; other engines show the plain image.
 */
export function WaterFilter() {
  return (
    <svg width="0" height="0" focusable="false" aria-hidden="true" style={{ position: "absolute" }}>
      <filter id="k-water" x="-5%" y="-5%" width="110%" height="110%">
        <feTurbulence type="fractalNoise" baseFrequency="0.012 0.02" numOctaves="2" seed="3" result="noise">
          <animate attributeName="baseFrequency" dur="3.2s" values="0.012 0.02;0.02 0.03;0.012 0.02" repeatCount="indefinite" />
        </feTurbulence>
        <feDisplacementMap in="SourceGraphic" in2="noise" scale="16" xChannelSelector="R" yChannelSelector="G" />
      </filter>
    </svg>
  );
}
