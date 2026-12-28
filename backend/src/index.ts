import { loadConfig } from "./config.js";
import { createApp } from "./app.js";
import { getFirebaseDb } from "./firebase.js";
import { AuthService } from "./services/authService.js";
import { FirestoreTeamStore } from "./services/firestoreTeamStore.js";
import { FirestoreYouTubeCredentialStore } from "./services/youtubeCredentialStore.js";

const config = loadConfig();
const db = getFirebaseDb(config);
const teamStore = new FirestoreTeamStore(db);
const authService = new AuthService(teamStore, config.ownerEmail);
const youtubeCredStore = new FirestoreYouTubeCredentialStore(db);

const app = createApp(config, {
  db,
  authService,
  teamStore,
  youtubeCredStore,
});

app.listen(config.port, () => {
  console.log(
    JSON.stringify({
      level: "info",
      msg: "YouTuber Sathi backend listening",
      port: config.port,
      projectId: config.gcpProjectId,
      databaseId: config.firestoreDatabaseId,
      phase: "phase-8-complete-backend",
    })
  );
});
