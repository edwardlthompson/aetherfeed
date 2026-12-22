import type { LanPoolSub } from "./lanPoolTypes";
import { loadLocalPool, saveLocalPool } from "./lanPoolStorage";
import { detectTauriInvoke } from "./tauriInvoke";

/**
 * Merge seed feeds from Compose Desktop into the local pool.
 * Keeps newer local entries when URLs collide.
 */
export function mergeSeedFeedsIntoPool(rawJson: string): number {
  let seedSubs: LanPoolSub[] = [];
  try {
    const parsed = JSON.parse(rawJson);
    if (Array.isArray(parsed)) {
      seedSubs = parsed.map((s) => ({
        url: s.url,
        title: s.title || "Untitled",
        kind: "news" as const,
        tag: (s.folder || "").toString(),
        updatedAt: Date.now(),
      }));
    }
  } catch {
    return 0;
  }

  if (seedSubs.length === 0) return 0;

  const pool = loadLocalPool();
  const existingUrls = new Set(pool.subs.map((s) => s.url));
  let importedCount = 0;

  for (const seed of seedSubs) {
    if (!existingUrls.has(seed.url)) {
      pool.subs.push(seed);
      importedCount++;
    } else {
      // URL exists — keep the newer entry
      const existing = pool.subs.find((s) => s.url === seed.url)!;
      if (seed.updatedAt > existing.updatedAt) {
        const idx = pool.subs.indexOf(existing);
        pool.subs[idx] = seed;
      }
    }
  }

  saveLocalPool(pool);
  return importedCount;
}

/**
 * Invoke Tauri to read seed-library.json and merge into local pool.
 */
export async function importComposeSeedFeeds(): Promise<number> {
  const invoke = detectTauriInvoke();
  if (!invoke) {
    console.warn("Tauri invoke not available (not running in Tauri app)");
    return 0;
  }
  try {
    const rawJson = await invoke<string>("import_compose_seed_feeds");
    return mergeSeedFeedsIntoPool(rawJson);
  } catch (err) {
    console.warn("Failed to import Compose seed feeds:", err);
    return 0;
  }
}
