import { describe, expect, it } from "vitest";
import { parsePodcastFeed } from "./parsePodcast";

describe("parsePodcastFeed", () => {
  it("keeps items with audio enclosures", () => {
    const xml = `<?xml version="1.0"?><rss><channel><title>Show</title>
      <item><title>Ep 1</title><guid>e1</guid>
      <enclosure url="https://cdn.ex/e1.mp3" type="audio/mpeg"/></item>
      <item><title>Skip</title><guid>s1</guid></item>
    </channel></rss>`;
    const doc = parsePodcastFeed(xml, "https://ex.test/pod.xml");
    expect(doc.showTitle).toBe("Show");
    expect(doc.episodes).toHaveLength(1);
    expect(doc.episodes[0].enclosureUrl).toBe("https://cdn.ex/e1.mp3");
    expect(doc.episodes[0].title).toBe("Ep 1");
  });

  it("reads channel itunes:image as show artwork", () => {
    const xml = `<?xml version="1.0"?><rss><channel>
      <title>Show</title>
      <itunes:image href="https://cdn.ex/show.png"/>
      <item><title>Ep 1</title><guid>e1</guid>
      <enclosure url="https://cdn.ex/e1.mp3" type="audio/mpeg"/></item>
    </channel></rss>`;
    const doc = parsePodcastFeed(xml, "https://ex.test/pod.xml");
    expect(doc.artworkUrl).toBe("https://cdn.ex/show.png");
  });

  it("reads channel image url as show artwork", () => {
    const xml = `<?xml version="1.0"?><rss><channel>
      <title>Show</title>
      <image><url>https://cdn.ex/show.jpg</url></image>
      <item><title>Ep 1</title><guid>e1</guid>
      <enclosure url="https://cdn.ex/e1.mp3" type="audio/mpeg"/></item>
    </channel></rss>`;
    const doc = parsePodcastFeed(xml, "https://ex.test/pod.xml");
    expect(doc.artworkUrl).toBe("https://cdn.ex/show.jpg");
  });

  it("sets per-item artworkUrl from itunes:image", () => {
    const xml = `<?xml version="1.0"?><rss><channel>
      <title>Show</title>
      <item><title>Ep 1</title><guid>e1</guid>
      <itunes:image href="https://cdn.ex/ep1.png"/>
      <enclosure url="https://cdn.ex/e1.mp3" type="audio/mpeg"/></item>
    </channel></rss>`;
    const doc = parsePodcastFeed(xml, "https://ex.test/pod.xml");
    expect(doc.episodes[0].artworkUrl).toBe("https://cdn.ex/ep1.png");
  });
});
