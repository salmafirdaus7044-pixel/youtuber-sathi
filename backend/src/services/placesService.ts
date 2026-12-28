import { DEFAULT_FOOD_AREAS } from "./foodTrendsService.js";

export interface PlaceResult {
  placeId: string;
  name: string;
  address: string;
  latitude: number | null;
  longitude: number | null;
  category: string | null;
  rating: number | null;
  userRatingCount: number | null;
  priceLevel: string | null;
  websiteUrl: string | null;
  googleMapsUrl: string | null;
  openNow: boolean | null;
  sourceProvider: "google_places_new";
  fetchedAt: string;
  suggestedVideoIdeas: string[];
}

export interface PlacesSearchResponse {
  status: "available" | "unavailable";
  mode: "manual" | "gps";
  queryLabel: string;
  message: string;
  places: PlaceResult[];
  fetchedAt: string;
  defaultAreas: readonly string[];
  dataPolicy: "live_places_only_no_fabrication";
}

interface GooglePlaceNewRaw {
  id?: string;
  displayName?: { text?: string };
  formattedAddress?: string;
  location?: { latitude?: number; longitude?: number };
  primaryTypeDisplayName?: { text?: string };
  rating?: number;
  userRatingCount?: number;
  priceLevel?: string;
  websiteUri?: string;
  googleMapsUri?: string;
  currentOpeningHours?: { openNow?: boolean };
}

export interface PlacesFetchLike {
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
    json(): Promise<{ places?: GooglePlaceNewRaw[]; error?: { message?: string } }>;
  }>;
}

const PLACES_FIELD_MASK = [
  "places.id",
  "places.displayName",
  "places.formattedAddress",
  "places.location",
  "places.primaryTypeDisplayName",
  "places.rating",
  "places.userRatingCount",
  "places.priceLevel",
  "places.websiteUri",
  "places.googleMapsUri",
  "places.currentOpeningHours.openNow",
].join(",");

function formatPriceLevel(raw?: string): string | null {
  switch (raw) {
    case "PRICE_LEVEL_FREE":
      return "Free";
    case "PRICE_LEVEL_INEXPENSIVE":
      return "Budget";
    case "PRICE_LEVEL_MODERATE":
      return "Moderate";
    case "PRICE_LEVEL_EXPENSIVE":
      return "Upscale";
    case "PRICE_LEVEL_VERY_EXPENSIVE":
      return "Fine Dining";
    default:
      return null;
  }
}

function buildConceptIdeas(name: string, category: string | null, areaLabel: string): string[] {
  const kind = category?.toLowerCase() ?? "food spot";
  return [
    `Honest first-visit review of ${name} (${kind}) in ${areaLabel}`,
    `Signature dish & value-for-money check at ${name}`,
    `Short Reel/Shorts hook: 30-second ambience + food test at ${name}`,
  ];
}

export function mapGooglePlace(
  raw: GooglePlaceNewRaw,
  areaLabel: string,
  fetchedAt: string
): PlaceResult | null {
  const placeId = raw.id?.trim();
  const name = raw.displayName?.text?.trim();
  const address = raw.formattedAddress?.trim();
  if (!placeId || !name || !address) return null;

  const category = raw.primaryTypeDisplayName?.text?.trim() || null;
  return {
    placeId,
    name,
    address,
    latitude:
      typeof raw.location?.latitude === "number" ? raw.location.latitude : null,
    longitude:
      typeof raw.location?.longitude === "number"
        ? raw.location.longitude
        : null,
    category,
    rating: typeof raw.rating === "number" ? raw.rating : null,
    userRatingCount:
      typeof raw.userRatingCount === "number" ? raw.userRatingCount : null,
    priceLevel: formatPriceLevel(raw.priceLevel),
    websiteUrl: raw.websiteUri?.startsWith("https://")
      ? raw.websiteUri
      : null,
    googleMapsUrl: raw.googleMapsUri?.startsWith("https://")
      ? raw.googleMapsUri
      : null,
    openNow:
      typeof raw.currentOpeningHours?.openNow === "boolean"
        ? raw.currentOpeningHours.openNow
        : null,
    sourceProvider: "google_places_new",
    fetchedAt,
    suggestedVideoIdeas: buildConceptIdeas(name, category, areaLabel),
  };
}

export class PlacesService {
  private readonly apiKey: string;
  private readonly fetchImpl: PlacesFetchLike;

  constructor(apiKey: string, fetchImpl: PlacesFetchLike = fetch) {
    this.apiKey = apiKey.trim();
    this.fetchImpl = fetchImpl;
  }

  async searchByArea(options: {
    area: string;
    query?: string;
    maxResultCount?: number;
  }): Promise<PlacesSearchResponse> {
    const fetchedAt = new Date().toISOString();
    const area = options.area.trim() || "Kolkata";
    const textQuery = options.query?.trim()
      ? `${options.query.trim()} in ${area}, West Bengal, India`
      : `cafes and restaurants in ${area}, West Bengal, India`;
    const maxResultCount = Math.min(Math.max(options.maxResultCount ?? 10, 1), 20);

    if (!this.apiKey) {
      return {
        status: "unavailable",
        mode: "manual",
        queryLabel: area,
        message:
          "Data unavailable: Google Places API (New) server key is not configured yet.",
        places: [],
        fetchedAt,
        defaultAreas: DEFAULT_FOOD_AREAS,
        dataPolicy: "live_places_only_no_fabrication",
      };
    }

    return this.executeRequest(
      "https://places.googleapis.com/v1/places:searchText",
      {
        textQuery,
        languageCode: "en",
        regionCode: "IN",
        maxResultCount,
      },
      "manual",
      area,
      fetchedAt
    );
  }

  async searchNearby(options: {
    latitude: number;
    longitude: number;
    radiusMeters?: number;
    maxResultCount?: number;
  }): Promise<PlacesSearchResponse> {
    const fetchedAt = new Date().toISOString();
    const radius = Math.min(Math.max(options.radiusMeters ?? 3000, 200), 20000);
    const maxResultCount = Math.min(Math.max(options.maxResultCount ?? 10, 1), 20);
    const queryLabel = `${options.latitude.toFixed(4)}, ${options.longitude.toFixed(4)}`;

    if (!this.apiKey) {
      return {
        status: "unavailable",
        mode: "gps",
        queryLabel,
        message:
          "Data unavailable: Google Places API (New) server key is not configured yet.",
        places: [],
        fetchedAt,
        defaultAreas: DEFAULT_FOOD_AREAS,
        dataPolicy: "live_places_only_no_fabrication",
      };
    }

    return this.executeRequest(
      "https://places.googleapis.com/v1/places:searchNearby",
      {
        includedTypes: ["restaurant", "cafe", "bakery"],
        maxResultCount,
        languageCode: "en",
        regionCode: "IN",
        locationRestriction: {
          circle: {
            center: {
              latitude: options.latitude,
              longitude: options.longitude,
            },
            radius,
          },
        },
      },
      "gps",
      queryLabel,
      fetchedAt
    );
  }

  private async executeRequest(
    endpoint: string,
    body: Record<string, unknown>,
    mode: "manual" | "gps",
    queryLabel: string,
    fetchedAt: string
  ): Promise<PlacesSearchResponse> {
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 8000);
    try {
      const resp = await this.fetchImpl(endpoint, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "X-Goog-Api-Key": this.apiKey,
          "X-Goog-FieldMask": PLACES_FIELD_MASK,
        },
        body: JSON.stringify(body),
        signal: controller.signal,
      });

      const payload = await resp.json();
      if (!resp.ok) {
        return {
          status: "unavailable",
          mode,
          queryLabel,
          message: `Data unavailable: Places API (New) returned HTTP ${resp.status}.`,
          places: [],
          fetchedAt,
          defaultAreas: DEFAULT_FOOD_AREAS,
          dataPolicy: "live_places_only_no_fabrication",
        };
      }

      const places = (payload.places ?? [])
        .map((raw) => mapGooglePlace(raw, queryLabel, fetchedAt))
        .filter((item): item is PlaceResult => item !== null);

      return {
        status: places.length > 0 ? "available" : "unavailable",
        mode,
        queryLabel,
        message:
          places.length > 0
            ? `${places.length} live venues loaded from Google Places API (New).`
            : `No live cafes or restaurants returned for "${queryLabel}".`,
        places,
        fetchedAt,
        defaultAreas: DEFAULT_FOOD_AREAS,
        dataPolicy: "live_places_only_no_fabrication",
      };
    } catch {
      return {
        status: "unavailable",
        mode,
        queryLabel,
        message: "Data unavailable: failed to contact Google Places API (New).",
        places: [],
        fetchedAt,
        defaultAreas: DEFAULT_FOOD_AREAS,
        dataPolicy: "live_places_only_no_fabrication",
      };
    } finally {
      clearTimeout(timeout);
    }
  }
}
