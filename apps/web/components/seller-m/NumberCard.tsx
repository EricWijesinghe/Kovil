import Link from "next/link";

export type CardTone = "action" | "warning" | "neutral";

export type NumberCardProps = {
  label: string;
  /** null = not wired yet; rendered as a dash, never as zero. */
  value: number | null;
  tone?: CardTone;
  /** Omitted when the list screen is not built yet: the card is shown, not tappable. */
  href?: string | undefined;
  unavailableLabel: string;
};

/** Pink only for action numbers, amber for deadlines; zero is gray (seller mobile rule, phase2 3.1). */
export function NumberCard({ label, value, tone = "neutral", href, unavailableLabel }: NumberCardProps) {
  const classes = ["k-seller-card", `k-seller-card-${tone}`, value === 0 ? "is-zero" : ""].filter(Boolean).join(" ");
  const aria = `${label}: ${value ?? unavailableLabel}`;
  const body = (
    <>
      <span className="k-seller-card-label">{label}</span>
      <b className="k-seller-card-value" data-testid="card-value">
        {value === null ? "—" : value}
      </b>
    </>
  );
  if (href === undefined) {
    return (
      <div className={classes} aria-label={aria}>
        {body}
      </div>
    );
  }
  return (
    <Link className={classes} href={href} aria-label={aria}>
      {body}
    </Link>
  );
}
