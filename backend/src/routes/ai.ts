import { Router } from "express";
import { z } from "zod";
import type { AiReviewService } from "../services/aiReviewService.js";

const reviewSchema = z.object({
  videoTitle: z.string().min(2).max(200),
  videoDescription: z.string().max(2000).optional(),
  publishedAt: z.string().max(64).optional(),
  views: z.number().finite().min(0).nullable().optional(),
  likes: z.number().finite().min(0).nullable().optional(),
  comments: z.number().finite().min(0).nullable().optional(),
  averageViewDurationSeconds: z.number().finite().min(0).nullable().optional(),
  averageViewPercentage: z.number().finite().min(0).max(1000).nullable().optional(),
  impressions: z.number().finite().min(0).nullable().optional(),
  clickThroughRatePercent: z.number().finite().min(0).max(100).nullable().optional(),
  ownerNotes: z.string().max(1500).optional(),
});

export function createAiRouter(aiReviewService: AiReviewService): Router {
  const router = Router();

  router.post("/api/v1/ai/review-video", async (req, res) => {
    const parsed = reviewSchema.safeParse(req.body);
    if (!parsed.success) {
      res.status(400).json({ error: "invalid_request", issues: parsed.error.issues });
      return;
    }
    const result = await aiReviewService.reviewVideo(parsed.data);
    res.json(result);
  });

  return router;
}
