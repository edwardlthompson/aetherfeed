import { describe, expect, it } from "vitest";
import { mergeSeedFeedsIntoPool } from "./seedImport";
import type { LanPoolSub } from "./lanPoolTypes";

describe("mergeSeedFeedsIntoPool", () => {
  it("maps seed feed object into LanPoolSub", () => {
    const seedJson = JSON.stringify([
      {
        id: "seed-1",
        title: "Seed Feed",
        url: "https://ex.test/feed.xml",
        kind: "rss" as const,
        updatedAt: Date.now(),
        folder: "News",
      },
    ]);
    const count = mergeSeedFeedsIntoPool(seedJson);
    expect(count).toBe(1);
  });

  it("preserves newer local entries when URLs collide", () => {
    // First, create a local pool with an entry
    const localSub: LanPoolSub = {
      title: "Local Feed",
      url: "https://ex.test/feed.xml",
      kind: "rss" as const,
      updatedAt: Date.now() + 1000, // Newer than seed
      tag: "Local",
    };
    localStorage.setItem(
      "af-lan-pool-v2",
      JSON.stringify({ version: 2, updatedAt: 0, subs: [localSub], reads: [], stars: [], playback: [] }),
    );

    const seedJson = JSON.stringify([
      {
        id: "seed-1",
        title: "Seed Feed",
        url: "https://ex.test/feed.xml",
        kind: "rss" as const,
        updatedAt: Date.now(), // Older than local
        folder: "News",
      },
    ]);

    const count = mergeSeedFeedsIntoPool(seedJson);
    
    // Should not add duplicate since local is newer
    expect(count).toBe(0);
    
    // Verify local entry preserved
    const pool = JSON.parse(localStorage.getItem("af-lan-pool-v2")!) as any;
    expect(pool.subs[0].title).toBe("Local Feed");
    expect(pool.subs[0].tag).toBe("Local");
  });

  it("adds seed feed when no local entry exists", () => {
    localStorage.removeItem("af-lan-pool-v2");
    
    const seedJson = JSON.stringify([
      {
        id: "seed-1",
        title: "New Seed Feed",
        url: "https://ex.test/new.xml",
        kind: "podcast" as const,
        updatedAt: Date.now(),
        folder: "Podcasts",
      },
    ]);

    const count = mergeSeedFeedsIntoPool(seedJson);
    expect(count).toBe(1);
    
    const pool = JSON.parse(localStorage.getItem("af-lan-pool-v2")!) as any;
    expect(pool.subs[0].title).toBe("New Seed Feed");
    expect(pool.subs[0].kind).toBe("news"); // seedImport.ts maps all to "news"
  });

  it("importComposeSeedFeeds returns count from Tauri invoke", async () => {
    const mockFeeds = JSON.stringify([
      { id: "seed-1", title: "Test Feed", url: "https://ex.test/feed.xml", kind: "rss" as const, updatedAt: Date.now(), folder: "News" }
    ]);
    
    // Mock Tauri invoke using __TAURI_INTERNALS__ (Tauri 2)
    const originalInternals = (globalThis as any).__TAURI_INTERNALS__;
    (globalThis as any).__TAURI_INTERNALS__ = {
      invoke: async () => mockFeeds
    };

    const { importComposeSeedFeeds } = await import("./seedImport");
    const count = await importComposeSeedFeeds();
    
    expect(count).toBe(1);
    
    // Restore original
    (globalThis as any).__TAURI_INTERNALS__ = originalInternals;
  });

  it("importComposeSeedFeeds returns 0 when Tauri invoke fails", async () => {
    // Mock Tauri invoke to throw
    const originalInternals = (globalThis as any).__TAURI_INTERNALS__;
    (globalThis as any).__TAURI_INTERNALS__ = {
      invoke: async () => { throw new Error("Not available"); }
    };

    const { importComposeSeedFeeds } = await import("./seedImport");
    const count = await importComposeSeedFeeds();
    
    expect(count).toBe(0);
    
    // Restore original
    (globalThis as any).__TAURI_INTERNALS__ = originalInternals;
  });
});
