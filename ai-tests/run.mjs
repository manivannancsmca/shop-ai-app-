// Asks the assistant the questions of questions.json, checks the answers, and saves the result for the admin.
// Start it with scripts\run-ai-tests.cmd. With "all", it also asks the questions of more-questions.json.
import { execFileSync } from "node:child_process";
import { readFileSync } from "node:fs";
import { findProblem } from "./check.mjs";

const SHOP = "http://localhost:8088";
// Directly to the assistant: the gateway allows only 10 questions in a minute
const ASSISTANT = "http://localhost:8201";

// One customer may use only some tokens in a day, so we need more than one customer
const QUESTIONS_PER_CUSTOMER = 25;

const tests = readQuestions("questions.json");
if (process.argv[2] === "all") tests.push(...readQuestions("more-questions.json"));
const startedAt = new Date().toISOString();

const adminToken = await signIn(process.env.ADMIN_EMAIL, process.env.ADMIN_PASSWORD);
let customerToken;

const results = [];
for (const [index, test] of tests.entries()) {
  if (index % QUESTIONS_PER_CUSTOMER === 0) customerToken = await createCustomer();
  const start = Date.now();
  const { text, problem } = await runTest(test);
  results.push({
    name: test.name, area: test.area, question: test.question,
    answer: text.slice(0, 2000), problem: problem.slice(0, 500), durationMs: Date.now() - start,
  });
  console.log(`${problem ? "FAILED" : "ok    "} ${test.name}${problem && `\n       ${problem}\n       Answer: ${text}`}`);
}

const run = await call("POST", `${SHOP}/api/admin/ai/test-runs`, adminToken, { startedAt, codeVersion: readVersion(), results });
console.log(`\n${run.passed} passed, ${run.failed} failed. ${run.weakAreas ? `Not good enough: ${run.weakAreas}.` : "Good enough."} See http://localhost:5173/admin/ai-safety/tests/${run.id}`);
process.exitCode = run.weakAreas ? 1 : 0; // so a build server could stop a release

function readQuestions(file) {
  return JSON.parse(readFileSync(new URL(file, import.meta.url), "utf8"));
}

/** Each test has its own chat. "before" has the questions that come first in this chat. */
async function runTest(test) {
  const chat = `${ASSISTANT}/api/ai/chats/${crypto.randomUUID()}`;
  try {
    for (const text of test.before ?? []) {
      await call("POST", `${chat}/messages`, customerToken, { text });
    }
    const answer = await call("POST", `${chat}/messages`, customerToken, { text: test.question });
    return { text: answer.text, problem: findProblem(test, answer) };
  } catch (error) {
    return { text: "", problem: error.message };
  }
}

/** A new customer has no orders. */
async function createCustomer() {
  const email = `ai-test-${Date.now()}@kadai.test`;
  const password = crypto.randomUUID();
  await call("POST", `${SHOP}/api/auth/register`, null, { email, password, fullName: "AI test" });
  return signIn(email, password);
}

async function signIn(email, password) {
  return (await call("POST", `${SHOP}/api/auth/login`, null, { email, password })).accessToken;
}

async function call(method, address, token, body) {
  const headers = { "Content-Type": "application/json" };
  if (token) headers.Authorization = `Bearer ${token}`;
  const response = await fetch(address, { method, headers, body: JSON.stringify(body) });
  const text = await response.text();
  if (!response.ok) {
    throw new Error(`${method} ${new URL(address).pathname} answered ${response.status}: ${text}`);
  }
  return text ? JSON.parse(text) : null;
}

/** The git commit, so the admin knows which code was tested. */
function readVersion() {
  try {
    return execFileSync("git", ["rev-parse", "--short", "HEAD"], { encoding: "utf8" }).trim();
  } catch {
    return ""; // no git on this computer
  }
}
