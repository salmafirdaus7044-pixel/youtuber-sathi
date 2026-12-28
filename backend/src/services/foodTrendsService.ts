export const DEFAULT_FOOD_AREAS = [
  "Kolkata",
  "Haroa",
  "Bhangar",
  "Basirhat",
  "Rajarhat",
] as const;

export type DefaultFoodArea = (typeof DEFAULT_FOOD_AREAS)[number];

export interface FoodTrendItem {
  id: string;
  title: string;
  sourceName: string;
  sourceUrl: string;
  publishedAt: string | null;
  area: string;
  evidenceType: "live_rss";
  whyItMayAttract: string;
  suggestedHook: string;
  fetchedAt: string;
}

export interface FoodTrendsResponse {
  status: "available" | "unavailable";
  area: string;
  regionCode: string;
  message: string;
  items: FoodTrendItem[];
  fetchedAt: string;
  dataPolicy: "food_only_live_sources_no_fabrication";
}

const FOOD_INCLUDE_PATTERNS = [
  /\bfood\b/i,
  /\bfoodie\b/i,
  /\bcafe\b/i,
  /\bcafé\b/i,
  /\brestaurant\b/i,
  /\bbiryani\b/i,
  /\bstreet food\b/i,
  /\bsweet/i,
  /\bmishti\b/i,
  /\brasgulla\b/i,
  /\broll\b/i,
  /\bmomo\b/i,
  /\btea\b/i,
  /\bchai\b/i,
  /\bcoffee\b/i,
  /\bbakery\b/i,
  /\bdessert\b/i,
  /\bpastry\b/i,
  /\bkitchen\b/i,
  /\bmenu\b/i,
  /\bdining\b/i,
  /\bbuffet\b/i,
  /\bthali\b/i,
  /\bhilsa\b/i,
  /\bilish\b/i,
  /\bpuchka\b/i,
  /\bphuchka\b/i,
  /\bkebab\b/i,
  /\bpizza\b/i,
  /\bburger\b/i,
  /\bchef\b/i,
  /\brecipe\b/i,
  /\bcuisine\b/i,
  /\bculinary\b/i,
  /\beat(?:ery|eries|ing)\b/i,
  /\bbrunch\b/i,
  /\bflavo[u]?r\b/i,
  /\bkhana\b/i,
  /\bkhabar\b/i,
  /\bdhaba\b/i,
  /\bfest(?:ival)?\b.*\bfood\b/i,
  /\bfood\b.*\bfest(?:ival)?\b/i,
];

const UNRELATED_EXCLUDE_PATTERNS = [
  /\b(?:election|parliament|mla|mp\b|minister|bjp|tmc|congress|political|protest|rally)\b/i,
  /\b(?:murder|robbery|accident|arrested|police\s+custody|rape|suicide|theft|scam)\b/i,
  /\b(?:cricket|ipl|football|mohun bagan|east bengal|world cup|match score)\b/i,
  /\b(?:stock market|sensex|nifty|share price|mutual fund|crypto)\b/i,
  /\b(?:horoscope|zodiac|box office|movie review|trailer release)\b/i,
];

export function isFoodRelatedHeadline(title: string): boolean {
  const cleaned = title.trim();
  if (!cleaned) return false;
  if (UNRELATED_EXCLUDE_PATTERNS.some((p) => p.test(cleaned))) return false;
  return FOOD_INCLUDE_PATTERNS.some((p) => p.test(cleaned));
}

function decodeXmlEntities(input: string): string {
  return input
    .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1")
    .replace(/&amp;/g, "&")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'")
    .replace(/&#x27;/gi, "'")
    .replace(/\s+/g, " ")
    .trim();
}

function extractTag(block: string, tag: string): string {
  const regex = new RegExp(`<${tag}(?:\\s[^>]*)?>([\\s\\S]*?)</${tag}>`, "i");
  const match = block.match(regex);
  return match?.[1] ? decodeXmlEntities(match[1]) : "";
}

function buildStableId(url: string, title: string): string {
  const seed = `${url}|${title}`;
  let hash = 2166136261;
  for (let i = 0; i < seed.length; i += 1) {
    hash ^= seed.charCodeAt(i);
    hash = Math.imul(hash, 16777619);
  }
  return `trend_${(hash >>> 0).toString(16)}`;
}

export function buildFoodRssUrl(area: string, customQuery?: string): string {
  const safeArea = area.trim() || "Kolkata";
  const topic = customQuery?.trim()
    ? `${customQuery.trim()} food OR cafe OR restaurant`
    : "(food OR cafe OR restaurant OR biryani OR \"street food\" OR sweet)";
  const q = encodeURIComponent(`${topic} ${safeArea}`);
  return `https://news.google.com/rss/search?q=${q}&hl=en-IN&gl=IN&ceid=IN:en`;
}

export function parseRssItems(
  xml: string,
  area: string,
  fetchedAt: string,
  maxItems = 15
): FoodTrendItem[] {
  const itemMatches = xml.match(/<item\b[\s\S]*?<\/item>/gi) ?? [];
  const results: FoodTrendItem[] = [];
  const seenUrls = new Set<string>();

  for (const rawItem of itemMatches) {
    const title = extractTag(rawItem, "title");
    const sourceUrl = extractTag(rawItem, "link");
    if (!title || !sourceUrl.startsWith("https://")) continue;
    if (!isFoodRelatedHeadline(title)) continue;
    if (seenUrls.has(sourceUrl)) continue;
    seenUrls.add(sourceUrl);

    const sourceName = extractTag(rawItem, "source") || "News RSS";
    const pubDateRaw = extractTag(rawItem, "pubDate");
    const parsedDate = pubDateRaw ? new Date(pubDateRaw) : null;
    const publishedAt =
      parsedDate && !Number.isNaN(parsedDate.getTime())
        ? parsedDate.toISOString()
        : null;

    const cleanHeadline = title.replace(/\s+-\s+[^-]+$/, "").trim();
    results.push({
      id: buildStableId(sourceUrl, title),
      title: cleanHeadline || title,
      sourceName,
      sourceUrl,
      publishedAt,
      area,
      evidenceType: "live_rss",
      whyItMayAttract: `Recent food coverage around ${area}; viewers searching local food news may engage with an on-ground tasting or verification vlog.`,
      suggestedHook: `Have you heard about "${(cleanHeadline || title).slice(0, 75)}"? We are checking the real story for The Umami Ledger.`,
      fetchedAt,
    });

    if (results.length >= maxItems) break;
  }

  return results;
}

export interface FetchLike {
  (url: string, init?: { signal?: AbortSignal; headers?: Record<string, string> }): Promise<{
    ok: boolean;
    status: number;
    text(): Promise<string>;
  }>;
}

export class FoodTrendsService {
  private readonly fetchImpl: FetchLike;
  private readonly extraFeeds: string[];

  constructor(fetchImpl: FetchLike = fetch, extraFeeds: string[] = []) {
    this.fetchImpl = fetchImpl;
    this.extraFeeds = extraFeeds;
  }

  async getFoodTrends(options: {
    area?: string;
    query?: string;
    limit?: number;
  }): Promise<FoodTrendsResponse> {
    const area = options.area?.trim() || "Kolkata";
    const limit = Math.min(Math.max(options.limit ?? 12, 1), 30);
    const fetchedAt = new Date().toISOString();

    const feedUrls = [
      buildFoodRssUrl(area, options.query),
      ...this.extraFeeds.filter((u) => u.startsWith("https://")),
    ];

    const collected: FoodTrendItem[] = [];
    let anyFetchSucceeded = false;

    for (const url of feedUrls) {
      const controller = new AbortController();
      const timeout = setTimeout(() => controller.abort(), 8000);
      try {
        const resp = await this.fetchImpl(url, {
          signal: controller.signal,
          headers: {
            "User-Agent": "YouTuberSathi/0.5 (+TheUmamiLedger)",
            Accept: "application/rss+xml, application/xml, text/xml",
          },
        });
        if (!resp.ok) continue;
        anyFetchSucceeded = true;
        const xml = await resp.text();
        collected.push(...parseRssItems(xml, area, fetchedAt, limit));
      } catch {
        // Swallow per-feed network error; return honest unavailable status if nothing succeeded.
      } finally {
        clearTimeout(timeout);
      }
    }

    const deduped = Array.from(
      new Map(collected.map((item) => [item.sourceUrl, item])).values()
    ).slice(0, limit);

    if (!anyFetchSucceeded) {
      return {
        status: "unavailable",
        area,
        regionCode: "IN",
        message:
          "Data unavailable: could not reach live food trend feeds right now.",
        items: [],
        fetchedAt,
        dataPolicy: "food_only_live_sources_no_fabrication",
      };
    }

    if (deduped.length === 0) {
      return {
        status: "unavailable",
        area,
        regionCode: "IN",
        message: `No verified food-only news trends matched "${area}" right now.`,
        items: [],
        fetchedAt,
        dataPolicy: "food_only_live_sources_no_fabrication",
      };
    }

    return {
      status: "available",
      area,
      regionCode: "IN",
      message: `${deduped.length} live food items fetched from RSS sources.`,
      items: deduped,
      fetchedAt,
      dataPolicy: "food_only_live_sources_no_fabrication",
    };
  }
}
