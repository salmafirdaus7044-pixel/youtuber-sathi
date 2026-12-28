export interface VideoReviewInput {
  videoTitle: string;
  videoDescription?: string;
  publishedAt?: string;
  views?: number | null;
  likes?: number | null;
  comments?: number | null;
  averageViewDurationSeconds?: number | null;
  averageViewPercentage?: number | null;
  impressions?: number | null;
  clickThroughRatePercent?: number | null;
  ownerNotes?: string;
}

export interface VideoReviewResponse {
  status: "available" | "unavailable";
  model: string;
  footageAnalyzed: false;
  recommendations: {
    hooks: string[];
    openingSequence: string[];
    thumbnails: string[];
    retention: string[];
    editing: string[];
    storytelling: string[];
    engagement: string[];
    futureIdeas: string[];
  } | null;
  limitations: string;
  message: string;
  generatedAt: string;
}

export interface GeminiFetchLike {
  (
    url: string,
    init: {
      method: "POST";
      headers: Record<string, string>;
      body: string;
      signal?: AbortSignal;
    }
  ): Promise<{
    ok: boolean;
    status: number;
    json(): Promise<any>;
  }>;
}

export function buildGroundedReviewPrompt(input: VideoReviewInput): string {
  const suppliedMetrics = JSON.stringify(
    {
      title: input.videoTitle,
      description: input.videoDescription ?? null,
      publishedAt: input.publishedAt ?? null,
      views: input.views ?? null,
      likes: input.likes ?? null,
      comments: input.comments ?? null,
      averageViewDurationSeconds: input.averageViewDurationSeconds ?? null,
      averageViewPercentage: input.averageViewPercentage ?? null,
      impressions: input.impressions ?? null,
      clickThroughRatePercent: input.clickThroughRatePercent ?? null,
      ownerNotes: input.ownerNotes ?? null,
    },
    null,
    2
  );

  return [
    "You are the AI Video Review Assistant for The Umami Ledger, a Bengali/Indian food blogging YouTube channel.",
    "STRICT GROUNDING RULES:",
    "- Use ONLY the supplied metrics and metadata below.",
    "- Video footage was NOT supplied. NEVER claim to have watched, seen, or heard the video frames, pacing, or audio.",
    "- Do NOT invent missing metrics (if impressions/CTR/retention are null, say they are unavailable).",
    "- Return ONLY valid JSON matching this exact object shape:",
    '{"hooks":[],"openingSequence":[],"thumbnails":[],"retention":[],"editing":[],"storytelling":[],"engagement":[],"futureIdeas":[]}',
    "- Provide 2 concise, practical suggestions per array.",
    "",
    "SUPPLIED DATA:",
    suppliedMetrics,
  ].join("\n");
}

export class AiReviewService {
  private readonly apiKey: string;
  private readonly model: string;
  private readonly fetchImpl: GeminiFetchLike;

  constructor(
    apiKey: string,
    model = "gemini-2.5-flash",
    fetchImpl: GeminiFetchLike = fetch
  ) {
    this.apiKey = apiKey.trim();
    this.model = model.trim() || "gemini-2.5-flash";
    this.fetchImpl = fetchImpl;
  }

  async reviewVideo(input: VideoReviewInput): Promise<VideoReviewResponse> {
    const generatedAt = new Date().toISOString();
    const limitations =
      "Based strictly on supplied metadata and fetched metrics. Raw video footage/audio was NOT supplied or analyzed.";

    if (!this.apiKey) {
      return {
        status: "unavailable",
        model: this.model,
        footageAnalyzed: false,
        recommendations: null,
        limitations,
        message:
          "Data unavailable: GEMINI_API_KEY is not configured on the backend. (Note: a personal Gemini subscription does not include API access.)",
        generatedAt,
      };
    }

    const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(this.model)}:generateContent?key=${encodeURIComponent(this.apiKey)}`;
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 15000);

    try {
      const resp = await this.fetchImpl(endpoint, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents: [{ parts: [{ text: buildGroundedReviewPrompt(input) }] }],
          generationConfig: {
            responseMimeType: "application/json",
            temperature: 0.4,
          },
        }),
        signal: controller.signal,
      });

      if (!resp.ok) {
        return {
          status: "unavailable",
          model: this.model,
          footageAnalyzed: false,
          recommendations: null,
          limitations,
          message: `Data unavailable: Gemini API returned HTTP ${resp.status}.`,
          generatedAt,
        };
      }

      const payload = await resp.json();
      const text = payload?.candidates?.[0]?.content?.parts?.[0]?.text;
      if (typeof text !== "string" || !text.trim()) {
        return {
          status: "unavailable",
          model: this.model,
          footageAnalyzed: false,
          recommendations: null,
          limitations,
          message: "Data unavailable: Gemini returned an empty response.",
          generatedAt,
        };
      }

      const parsed = JSON.parse(text) as Record<string, unknown>;
      const strArray = (k: string): string[] =>
        Array.isArray(parsed[k])
          ? (parsed[k] as unknown[])
              .map((v) => String(v).trim())
              .filter(Boolean)
              .slice(0, 5)
          : [];

      return {
        status: "available",
        model: this.model,
        footageAnalyzed: false,
        recommendations: {
          hooks: strArray("hooks"),
          openingSequence: strArray("openingSequence"),
          thumbnails: strArray("thumbnails"),
          retention: strArray("retention"),
          editing: strArray("editing"),
          storytelling: strArray("storytelling"),
          engagement: strArray("engagement"),
          futureIdeas: strArray("futureIdeas"),
        },
        limitations,
        message: "Recommendations generated from supplied metadata and metrics.",
        generatedAt,
      };
    } catch {
      return {
        status: "unavailable",
        model: this.model,
        footageAnalyzed: false,
        recommendations: null,
        limitations,
        message: "Data unavailable: could not parse or reach Gemini API.",
        generatedAt,
      };
    } finally {
      clearTimeout(timeout);
    }
  }
}
