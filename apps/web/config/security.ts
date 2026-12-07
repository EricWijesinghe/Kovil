export type OriginEnv = { api: string; ads: string; media: string };

const origin = (value: string): string => value.trim();

export function contentSecurityPolicy(env: OriginEnv, isDev: boolean): string {
  // shortcut: 'unsafe-inline' for Next bootstrap scripts, replace with per-request nonces when middleware nonces land
  const scriptSrc = isDev ? "'self' 'unsafe-inline' 'unsafe-eval'" : "'self' 'unsafe-inline'";
  return [
    "default-src 'self'",
    `script-src ${scriptSrc}`,
    "style-src 'self' 'unsafe-inline'",
    `img-src 'self' data: blob: ${origin(env.media)}`.trimEnd(),
    "font-src 'self'",
    `connect-src 'self' ${origin(env.api)}`.trimEnd(),
    `frame-src ${origin(env.ads) || "'none'"}`,
    "frame-ancestors 'none'",
    "base-uri 'self'",
    "form-action 'self'",
    "object-src 'none'",
  ].join("; ");
}

export function securityHeaders(csp: string): { key: string; value: string }[] {
  return [
    { key: "Content-Security-Policy", value: csp },
    { key: "Strict-Transport-Security", value: "max-age=63072000; includeSubDomains; preload" },
    { key: "X-Content-Type-Options", value: "nosniff" },
    { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
    { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
  ];
}
