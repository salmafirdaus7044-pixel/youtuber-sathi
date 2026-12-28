import { loadConfig } from "./config.js";
import { createApp } from "./app.js";

const config = loadConfig();
const app = createApp(config);

app.listen(config.port, () => {
  console.log(
    JSON.stringify({
      level: "info",
      msg: "YouTuber Sathi backend listening",
      port: config.port,
      projectId: config.gcpProjectId,
      databaseId: config.firestoreDatabaseId,
    })
  );
});
