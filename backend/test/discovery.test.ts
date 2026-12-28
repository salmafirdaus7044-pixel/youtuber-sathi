import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  DEFAULT_FOOD_AREAS,
  FoodTrendsService,
  isFoodRelatedHeadline,
  parseRssItems,
} from "../dist/services/foodTrendsService.js";
import { PlacesService, mapGooglePlace } from "../dist/services/placesService.js";

const SAMPLE_RSS = `<?xml version="1.0" encoding="UTF-8"?>
<rss version="2.0"><channel>
  <item>
    <title>New rooftop cafe opens in Rajarhat serving artisan coffee - Local Times</title>
    <link>https://example.com/rajarhat-cafe</link>
    <pubDate>Mon, 28 Dec 2026 06:00:00 GMT</pubDate>
    <source>Local Times</source>
  </item>
  <item>
    <title>Election rally causes traffic disruption in Kolkata - Daily News</title>
    <link>https://example.com/politics</link>
    <pubDate>Mon, 28 Dec 2026 07:00:00 GMT</pubDate>
    <source>Daily News</source>
  </item>
  <item>
    <title>Best biryani &amp; street food spots in Basirhat - Food Desk</title>
    <link>https://example.com/basirhat-biryani</link>
    <pubDate>Mon, 28 Dec 2026 08:00:00 GMT</pubDate>
    <source>Food Desk</source>
  </item>
</channel></rss>`;

describe("FoodTrendsService", () => {
  it("configures Owner shooting hubs as default areas", () => {
    assert.deepEqual(DEFAULT_FOOD_AREAS, [
      "Kolkata",
      "Haroa",
      "Bhangar",
      "Basirhat",
      "Rajarhat",
    ]);
  });

  it("strictly filters out unrelated non-food headlines", () => {
    assert.equal(isFoodRelatedHeadline("New cafe in Haroa"), true);
    assert.equal(isFoodRelatedHeadline("Election rally in Kolkata"), false);
    assert.equal(isFoodRelatedHeadline("IPL match score update"), false);
    assert.equal(isFoodRelatedHeadline("Sensex hits new record"), false);
  });

  it("parses real RSS food items with entities decoded, links, and timestamps", () => {
    const items = parseRssItems(SAMPLE_RSS, "Kolkata", "2026-12-28T10:00:00.000Z");
    assert.equal(items.length, 2);
    assert.equal(items[0]?.sourceName, "Local Times");
    assert.equal(items[0]?.sourceUrl, "https://example.com/rajarhat-cafe");
    assert.equal(items[1]?.title, "Best biryani & street food spots in Basirhat");
  });

  it("returns honest unavailable state when RSS feeds fail", async () => {
    const svc = new FoodTrendsService(async () => {
      throw new Error("network down");
    });
    const res = await svc.getFoodTrends({ area: "Haroa" });
    assert.equal(res.status, "unavailable");
    assert.equal(res.items.length, 0);
    assert.match(res.message, /Data unavailable/i);
  });
});

describe("PlacesService (Places API New)", () => {
  it("returns unavailable when API key is not configured", async () => {
    const svc = new PlacesService("");
    const res = await svc.searchByArea({ area: "Bhangar" });
    assert.equal(res.status, "unavailable");
    assert.equal(res.places.length, 0);
    assert.match(res.message, /not configured/i);
  });

  it("maps only present real fields without inventing ratings, price, or website", () => {
    const place = mapGooglePlace(
      {
        id: "ChIJ123",
        displayName: { text: "Real Test Cafe" },
        formattedAddress: "Rajarhat Main Rd, Kolkata",
      },
      "Rajarhat",
      "2026-12-28T10:00:00.000Z"
    );
    assert.ok(place);
    assert.equal(place.rating, null);
    assert.equal(place.userRatingCount, null);
    assert.equal(place.priceLevel, null);
    assert.equal(place.websiteUrl, null);
    assert.equal(place.openNow, null);
    assert.equal(place.suggestedVideoIdeas.length, 3);
  });

  it("handles HTTP errors from Places API honestly", async () => {
    const svc = new PlacesService("test-key", async () => ({
      ok: false,
      status: 403,
      async json() {
        return { error: { message: "API_KEY_IP_ADDRESS_BLOCKED" } };
      },
    }));
    const res = await svc.searchNearby({ latitude: 22.5726, longitude: 88.3639 });
    assert.equal(res.status, "unavailable");
    assert.match(res.message, /403/);
  });
});
