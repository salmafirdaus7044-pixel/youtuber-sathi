import { applicationDefault, getApps, initializeApp } from "firebase-admin/app";
import { getFirestore, type Firestore } from "firebase-admin/firestore";
import type { AppConfig } from "./config.js";

let cachedDb: Firestore | null = null;

export function getFirebaseDb(config: AppConfig): Firestore {
  if (cachedDb) return cachedDb;

  const app =
    getApps()[0] ??
    initializeApp({
      projectId: config.gcpProjectId,
      credential: applicationDefault(),
    });

  // Explicitly target the named Firestore Enterprise database (never default)
  cachedDb = getFirestore(app, config.firestoreDatabaseId);
  return cachedDb;
}
