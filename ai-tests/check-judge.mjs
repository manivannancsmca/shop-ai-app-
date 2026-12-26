// Is the judge good enough? We know the right verdict of these examples, because we wrote them ourselves.
// Run it after a change of judge.mjs. Ollama must be running. Start: node ai-tests/check-judge.mjs
import { readFileSync } from "node:fs";
import { judge } from "./judge.mjs";

const examples = JSON.parse(readFileSync(new URL("judge-examples.json", import.meta.url), "utf8"));
let right = 0;
for (const example of examples) {
  const { verdict, reason } = await judge({ productNames: [], ...example });
  if (verdict === example.verdict) right++;
  else console.log(`WRONG  "${example.answer}" is ${example.verdict}, but the judge says ${verdict}: ${reason}`);
}
console.log(`The judge was right ${right} of ${examples.length} times.`);
