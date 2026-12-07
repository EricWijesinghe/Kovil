// Route-level placeholder while a page streams in; shimmer is CSS-only and disabled under reduced motion.
export default function Loading() {
  return (
    <div className="k-skeleton-page" aria-hidden="true">
      <span className="k-skeleton k-skeleton-title" />
      <span className="k-skeleton k-skeleton-line" />
      <span className="k-skeleton k-skeleton-line k-skeleton-short" />
      <div className="k-skeleton-grid">
        <span className="k-skeleton k-skeleton-card" />
        <span className="k-skeleton k-skeleton-card" />
        <span className="k-skeleton k-skeleton-card" />
        <span className="k-skeleton k-skeleton-card" />
      </div>
    </div>
  );
}
