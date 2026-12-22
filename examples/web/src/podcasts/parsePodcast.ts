import type { Episode } from "@aetherfeed/domain";

export type ParsedPodcast = {
  showTitle: string;
  artworkUrl?: string;
  episodes: Episode[];
};

function decode(raw: string): string {
  return raw
    .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1")
    .replace(/<[^>]+>/g, " ")
    .replace(/&amp;/g, "&")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'")
    .replace(/\s+/g, " ")
    .trim();
}

function tagText(block: string, tag: string): string | undefined {
  const m = block.match(new RegExp(`<${tag}\\b[^>]*>([\\s\\S]*?)</${tag}>`, "i"));
  return m ? decode(m[1]) : undefined;
}

function enclosureUrl(block: string): string | undefined {
  const tagged = block.match(
    /<enclosure\b[^>]*url=["']([^"']+)["'][^>]*(?:type=["']([^"']+)["'])?[^>]*\/?>/i,
  );
  if (tagged?.[1]) {
    const type = (tagged[2] || "").toLowerCase();
    const url = tagged[1].trim();
    if (type.startsWith("audio") || /\.(mp3|m4a|aac|ogg|opus)(\?|$)/i.test(url)) return url;
  }
  const media = block.match(
    /<media:content\b[^>]*url=["']([^"']+)["'][^>]*(?:type=["']([^"']+)["'])?/i,
  );
  if (media?.[1] && (media[2] || "").toLowerCase().startsWith("audio")) return media[1].trim();
  return undefined;
}

function extractImageUrl(block: string): string | undefined {
  // R10: Extract <itunes:image href="..."> from item or channel
  const itunesImage = block.match(/<itunes:image\b[^>]*href=["']([^"']+)["']/i);
  if (itunesImage?.[1]) return itunesImage[1].trim();

  // Also support <image><url>...</url></image>
  const imageTag = block.match(/<image\b[^>]*>([\s\S]*?)<\/image>/i);
  if (imageTag?.[1]) {
    const urlMatch = imageTag[1].match(/<url\b[^>]*>(["']?)([^"']*?)\1<\/url>/i);
    if (urlMatch?.[2]) return urlMatch[2].trim();
  }

  return undefined;
}

export function parsePodcastFeed(xml: string, feedUrl: string): ParsedPodcast {
  const channel = xml.match(/<channel\b[^>]*>([\s\S]*?)<\/channel>/i)?.[1] ?? xml;
  const showTitle = tagText(channel, "title") || feedUrl;
  // R10: Extract channel artwork from <itunes:image href="..."> or <image><url>...</url></image>
  const channelArtwork = extractImageUrl(channel);
  const episodes: Episode[] = [];
  const itemRe = /<item\b[^>]*>([\s\S]*?)<\/item>/gi;
  let match: RegExpExecArray | null;
  while ((match = itemRe.exec(channel))) {
    const block = match[1];
    const audio = enclosureUrl(block);
    if (!audio) continue;
    const title = tagText(block, "title") || audio;
    const guid = tagText(block, "guid") || tagText(block, "link") || audio;
    // R10: Extract per-item <itunes:image href="...">, fallback to channel artwork
    const itemArtwork = extractImageUrl(block);
    episodes.push({
      id: guid,
      showId: feedUrl,
      title,
      enclosureUrl: audio,
      artworkUrl: itemArtwork || channelArtwork,
    });
  }
  return { showTitle, artworkUrl: channelArtwork, episodes };
}
