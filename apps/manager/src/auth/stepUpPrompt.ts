import type { StepUpPrompt } from "./stepUp";

/** One pending TOTP prompt at a time, rendered by StepUpHost. A new request cancels the previous one. */
export interface PendingPrompt {
  /** Increments per prompt so the sheet remounts with an empty field. */
  readonly id: number;
  readonly invalid: boolean;
  submit(code: string): void;
  cancel(): void;
}

export function createPromptStore() {
  let current: PendingPrompt | null = null;
  let seq = 0;
  const listeners = new Set<() => void>();
  const publish = (next: PendingPrompt | null) => {
    current = next;
    listeners.forEach((l) => l());
  };

  const prompt: StepUpPrompt = (invalid) => {
    current?.cancel();
    return new Promise<string | null>((resolve) => {
      const settle = (value: string | null) => {
        if (current === pending) publish(null);
        resolve(value);
      };
      const pending: PendingPrompt = {
        id: ++seq,
        invalid,
        submit: (code) => settle(code.trim()),
        cancel: () => settle(null),
      };
      publish(pending);
    });
  };

  return {
    prompt,
    get: (): PendingPrompt | null => current,
    subscribe: (listener: () => void): (() => void) => {
      listeners.add(listener);
      return () => {
        listeners.delete(listener);
      };
    },
  };
}

export const stepUpPrompts = createPromptStore();
