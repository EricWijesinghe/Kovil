import Link from "next/link";

export type CardTone = "action" | "warning" | "neutral";

export type NumberCardProps = {
  label: string;
  /** null = not wired yet; rendered as a dash, never as zero. */
  value: number | null;
  tone?: CardTone;
  href: string;
  unavailableLabel: string;
};

/** Pink only for action numbers, amber for deadlines; zero is gray (seller mobile rule, phase2 3.1). */
export function NumberCard({ label, value, tone = "neutral", href, unavailableLabel }: NumberCardProps) {
  const classes = ["k-seller-card", `k-seller-card-${tone}`, value === 0 ? "is-zero" : ""].filter(Boolean).join(" ");
  return (
    <Link className={classes} href={href} aria-label={`${label}: ${value ?? unavailableLabel}`}>
      <span className="k-seller-card-label">{label}</span>
      <b className="k-seller-card-value" data-testid="card-value">
        {value === null ? "—" : value}
      </b>
    </Link>
  );
}
