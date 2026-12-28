import { loadConfig } from "./config.js";
import { createApp } from "./app.js";
import { getFirebaseDb } from "./firebase.js";
import { AuthService } from "./services/authService.js";
import { FirestoreTeamStore } from "./services/firestoreTeamStore.js";

const config = loadConfig();
const db = getFirebaseDb(config);
const teamStore = new FirestoreTeamStore(db);
const authService = new AuthService(teamStore, config.ownerEmail);

const app = createApp(config, { authService, teamStore });

app.listen(config.port, () => {
  console.log(
    JSON.stringify({
      level: "info",
      msg: "YouTuber Sathi backend listening",
      port: config.port,
      projectId: config.gcpProjectId,
      databaseId: config.firestoreDatabaseId,
      phase: "phase-5-discovery",
    })
  );
});
