import type { Article } from "@aetherfeed/domain";

export type ParsedFeed = { articles: Article[] };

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

function itemImage(block: string): string | undefined {
  // R3: <media:thumbnail url="...">
  const thumbnail = block.match(/<media:thumbnail\b[^>]*url=["']([^"']+)["']/i);
  if (thumbnail?.[1]) return normalizeUrl(thumbnail[1].trim());

  // R4: <media:content ... url="..."> when it has an image extension OR medium="image" OR type="image/..."
  const mediaContent = block.match(/<media:content\b([^>]*)>/i);
  if (mediaContent) {
    const attrs = mediaContent[1];
    const hasImageExt = /\.(?:jpe?g|png|webp|gif|bmp|svg)(?:\s|$)/i.test(attrs);
    const hasMediumImage = /medium=["']image["']/i.test(attrs);
    const hasTypeImage = /type=["']image\//i.test(attrs);
    if (hasImageExt || hasMediumImage || hasTypeImage) {
      const urlMatch = attrs.match(/url=["']([^"']+)["']/);
      if (urlMatch?.[1]) return normalizeUrl(urlMatch[1].trim());
    }
  }

  // R5: <itunes:image href="...">
  const itunesImage = block.match(/<itunes:image\b[^>]*href=["']([^"']+)["']/i);
  if (itunesImage?.[1]) return normalizeUrl(itunesImage[1].trim());

  // R6: <link rel="enclosure" type="image/..." href="...">
  const linkEnclosure = block.match(/<link\b[^>]*rel=["']enclosure["'][^>]*type=["']image\/[^"']*["'][^>]*href=["']([^"']+)["']/i) ||
                       block.match(/<link\b[^>]*type=["']image\/[^"']*["'][^>]*rel=["']enclosure["'][^>]*href=["']([^"']+)["']/i);
  if (linkEnclosure?.[1]) return normalizeUrl(linkEnclosure[1].trim());

  // R7: <enclosure url="..." type="image/...">
  const enclosure = block.match(/<enclosure\b[^>]*url=["']([^"']+)["'][^>]*type=["']image\/[^"']*["']/i) ||
                    block.match(/<enclosure\b[^>]*type=["']image\/[^"']*["'][^>]*url=["']([^"']+)["']/i);
  if (enclosure?.[1]) return normalizeUrl(enclosure[1].trim());

  // R8: <img src="..."> inside content:encoded or description/summary
  const imgTag = block.match(/<img\b[^>]*src=["']([^"']+)["']/i);
  if (imgTag?.[1]) return normalizeUrl(imgTag[1].trim());

  return undefined;
}

function normalizeUrl(url: string): string | undefined {
  const trimmed = url.trim();
  if (!trimmed) return undefined;
  if (trimmed.startsWith("//")) return `https:${trimmed}`;
  return trimmed.startsWith("http") ? trimmed : undefined;
}

function linkHref(block: string): string | undefined {
  const href = block.match(/<link\b[^>]*href=["']([^"']+)["'][^>]*\/?>/i);
  if (href?.[1]) return href[1].trim();
  return tagText(block, "link");
}

function parseRss(xml: string, baseUrl: string): ParsedFeed {
  const channel = xml.match(/<channel\b[^>]*>([\s\S]*?)<\/channel>/i)?.[1] ?? xml;
  const feedId = tagText(channel, "link") || baseUrl;
  // R9: Extract channel fallback image from <image><url>...</url></image>
  const channelImageMatch = channel.match(/<image\b[^>]*>([\s\S]*?)<\/image>/i);
  const channelImageUrl = channelImageMatch?.[1]
    ? normalizeUrl(channelImageMatch[1].match(/<url\b[^>]*>(["']?)([^"']*?)\1<\/url>/i)?.[2]?.trim() || "")
    : undefined;
  const articles: Article[] = [];
  const itemRe = /<item\b[^>]*>([\s\S]*?)<\/item>/gi;
  let match: RegExpExecArray | null;
  while ((match = itemRe.exec(channel))) {
    const block = match[1];
    const title = tagText(block, "title");
    if (!title) continue;
    const link = tagText(block, "link") || "";
    const guid = tagText(block, "guid") || link || title;
    const url = link || guid;
    const itemImg = itemImage(block);
    articles.push({
      id: guid,
      feedId,
      title,
      url,
      summary: tagText(block, "description"),
      imageUrl: itemImg || channelImageUrl, // R9: fallback to channel image
    });
  }
  return { articles };
}

function parseAtom(xml: string, baseUrl: string): ParsedFeed {
  const feedId = tagText(xml, "id") || linkHref(xml) || baseUrl;
  // R9: Extract channel fallback image from <image><url>...</url></image>
  const channelImageMatch = xml.match(/<image\b[^>]*>([\s\S]*?)<\/image>/i);
  const channelImageUrl = channelImageMatch?.[1]
    ? normalizeUrl(channelImageMatch[1].match(/<url\b[^>]*>(["']?)([^"']*?)\1<\/url>/i)?.[2]?.trim() || "")
    : undefined;
  const articles: Article[] = [];
  const entryRe = /<entry\b[^>]*>([\s\S]*?)<\/entry>/gi;
  let match: RegExpExecArray | null;
  while ((match = entryRe.exec(xml))) {
    const block = match[1];
    const id = tagText(block, "id");
    if (!id) continue;
    const itemImg = itemImage(block);
    articles.push({
      id,
      feedId,
      title: tagText(block, "title") || id,
      url: linkHref(block) || id,
      summary: tagText(block, "summary") || tagText(block, "content"),
      imageUrl: itemImg || channelImageUrl, // R9: fallback to channel image
    });
  }
  return { articles };
}

export function parseFeed(xml: string, baseUrl: string): ParsedFeed {
  const lower = xml.slice(0, 400).toLowerCase();
  if (lower.includes("<rss") || lower.includes("<channel")) {
    return parseRss(xml, baseUrl);
  }
  if (lower.includes("<feed") || xml.toLowerCase().includes("<entry")) {
    return parseAtom(xml, baseUrl);
  }
  return { articles: [] };
}
