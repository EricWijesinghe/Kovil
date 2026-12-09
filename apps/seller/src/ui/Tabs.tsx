import { Link } from "@tanstack/react-router";

/** Prototype `.ptb`: underline tabs. `to` is a router path; the active tab is the one matching `active`. */
export function Tabs({ items, active }: { readonly items: readonly { readonly key: string; readonly label: string; readonly to: string }[]; readonly active: string }) {
  return (
    <nav className="mb-3.5 flex gap-1 border-b border-[#e5e5e5]" aria-label="tabs">
      {items.map((item) => (
        <Link
          key={item.key}
          to={item.to}
          className={`px-3.5 py-2.5 text-sm ${item.key === active ? "font-bold text-ink shadow-[inset_0_-2px_#111]" : "text-[#777777]"}`}
        >
          {item.label}
        </Link>
      ))}
    </nav>
  );
}
