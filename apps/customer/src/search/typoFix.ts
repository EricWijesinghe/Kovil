/** Edit distance (insert, delete, substitute) between two strings. */
export function editDistance(a: string, b: string): number {
  let previous = Array.from({ length: b.length + 1 }, (_, j) => j);
  for (let i = 1; i <= a.length; i++) {
    const current = [i];
    for (let j = 1; j <= b.length; j++) {
      const substitute = (previous[j - 1] ?? 0) + (a[i - 1] === b[j - 1] ? 0 : 1);
      current[j] = Math.min(substitute, (previous[j] ?? 0) + 1, (current[j - 1] ?? 0) + 1);
    }
    previous = current;
  }
  return previous[b.length] ?? 0;
}

export const TYPO_MIN_LENGTH = 4;
export const TYPO_MAX_EDITS = 2;

/** Query with each misspelled word replaced by its closest vocabulary word, or null when nothing changes. Mirrors the server fix for the mock API. */
export function correctTypos(query: string, vocabulary: readonly string[]): string | null {
  let changed = false;
  const words = query.split(" ").map((word) => {
    if (word.length < TYPO_MIN_LENGTH || vocabulary.includes(word)) return word;
    let best: { term: string; edits: number } | null = null;
    for (const term of vocabulary) {
      const edits = editDistance(word, term);
      if (edits <= TYPO_MAX_EDITS && (!best || edits < best.edits || (edits === best.edits && term < best.term))) best = { term, edits };
    }
    if (!best) return word;
    changed = true;
    return best.term;
  });
  return changed ? words.join(" ") : null;
}
