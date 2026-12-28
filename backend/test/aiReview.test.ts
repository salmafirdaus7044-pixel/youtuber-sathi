import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  AiReviewService,
  buildGroundedReviewPrompt,
} from "../dist/services/aiReviewService.js";

describe("AiReviewService (Gemini)", () => {
  it("reports unavailable honestly when GEMINI_API_KEY is missing", async () => {
    const svc = new AiReviewService("");
    const res = await svc.reviewVideo({ videoTitle: "Rajarhat Cafe Tour" });
    assert.equal(res.status, "unavailable");
    assert.equal(res.footageAnalyzed, false);
    assert.match(res.message, /subscription does not include API access/i);
  });

  it("prompt explicitly forbids claiming video footage was analyzed or inventing metrics", () => {
    const prompt = buildGroundedReviewPrompt({
      videoTitle: "Bhangar Street Food",
      views: 1500,
      impressions: null,
    });
    assert.match(prompt, /footage was NOT supplied/i);
    assert.match(prompt, /Do NOT invent missing metrics/i);
  });

  it("parses structured JSON recommendations cleanly", async () => {
    const svc = new AiReviewService("test-key", "gemini-2.5-flash", async () => ({
      ok: true,
      status: 200,
      async json() {
        return {
          candidates: [
            {
              content: {
                parts: [
                  {
                    text: JSON.stringify({
                      hooks: ["Start with the price reveal in 3 seconds"],
                      openingSequence: ["Lead with the hero dish name"],
                      thumbnails: ["High-contrast food close-up"],
                      retention: ["Cut filler intros"],
                      editing: ["Tighten transitions"],
                      storytelling: ["Share honest value verdict"],
                      engagement: ["Pin a poll question"],
                      futureIdeas: ["Compare Basirhat vs Kolkata biryani"],
                    }),
                  },
                ],
              },
            },
          ],
        };
      },
    }));

    const res = await svc.reviewVideo({ videoTitle: "Test Video", views: 500 });
    assert.equal(res.status, "available");
    assert.equal(res.footageAnalyzed, false);
    assert.equal(res.recommendations?.hooks.length, 1);
  });
});
