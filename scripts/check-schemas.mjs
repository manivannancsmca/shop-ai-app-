// Each service has its own copy of the event schemas it uses. All copies of one schema must be the same.
// If somebody changes only one copy, this script finds it before the shop runs.
// Run it from the project folder: node scripts/check-schemas.mjs
import { readFileSync, readdirSync, existsSync } from "node:fs";

const firstCopies = new Map(); // file name -> the first copy we found
let problems = 0;

for (const service of readdirSync("services")) {
  const folder = `services/${service}/src/main/avro`;
  if (!existsSync(folder)) continue;

  for (const name of readdirSync(folder)) {
    const path = `${folder}/${name}`;
    // Reading it as JSON ignores spaces and line ends
    const schema = JSON.stringify(JSON.parse(readFileSync(path, "utf8")));
    const first = firstCopies.get(name);

    if (!first) {
      firstCopies.set(name, { path, schema });
    } else if (first.schema !== schema) {
      console.log(`Different: ${path} and ${first.path}`);
      problems++;
    }
  }
}

console.log(`${firstCopies.size} schemas, ${problems} problems`);
if (problems > 0) process.exitCode = 1;
