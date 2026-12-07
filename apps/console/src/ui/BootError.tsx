/** Shown when startup config is invalid, instead of a blank page. Messages name env keys only. */
export function BootError({ error }: { error: unknown }) {
  const message = error instanceof Error ? error.message : "Unknown startup error";
  return (
    <main className="console-canvas flex min-h-dvh items-center justify-center p-6">
      <section role="alert" className="glass max-w-md p-6">
        <h1 className="mb-2 text-lg font-semibold">KOVIL console failed to start</h1>
        <p className="text-sm text-dim">{message}</p>
      </section>
    </main>
  );
}
