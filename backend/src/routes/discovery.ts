import { Router } from "express";
import { z } from "zod";
import {
  DEFAULT_FOOD_AREAS,
  type FoodTrendsService,
} from "../services/foodTrendsService.js";
import type { PlacesService } from "../services/placesService.js";

const coordsSchema = z.object({
  lat: z.coerce.number().min(-90).max(90),
  lng: z.coerce.number().min(-180).max(180),
  radiusMeters: z.coerce.number().min(200).max(20000).optional(),
});

export function createDiscoveryRouter(
  foodTrendsService: FoodTrendsService,
  placesService: PlacesService
): Router {
  const router = Router();

  router.get("/api/v1/discovery/areas", (_req, res) => {
    res.json({
      regionCode: "IN",
      state: "West Bengal",
      defaultAreas: DEFAULT_FOOD_AREAS,
    });
  });

  router.get("/api/v1/trends/food", async (req, res) => {
    const area = typeof req.query.area === "string" ? req.query.area : "Kolkata";
    const query = typeof req.query.q === "string" ? req.query.q : undefined;
    const result = await foodTrendsService.getFoodTrends({ area, query });
    res.json(result);
  });

  router.get("/api/v1/places/search", async (req, res) => {
    const hasLat = typeof req.query.lat === "string";
    const hasLng = typeof req.query.lng === "string";

    if (hasLat || hasLng) {
      const parsed = coordsSchema.safeParse(req.query);
      if (!parsed.success) {
        res.status(400).json({
          error: "invalid_coordinates",
          issues: parsed.error.issues,
        });
        return;
      }
      const result = await placesService.searchNearby({
        latitude: parsed.data.lat,
        longitude: parsed.data.lng,
        radiusMeters: parsed.data.radiusMeters,
      });
      res.json(result);
      return;
    }

    const area = typeof req.query.area === "string" ? req.query.area : "Kolkata";
    const query = typeof req.query.q === "string" ? req.query.q : undefined;
    const result = await placesService.searchByArea({ area, query });
    res.json(result);
  });

  return router;
}
