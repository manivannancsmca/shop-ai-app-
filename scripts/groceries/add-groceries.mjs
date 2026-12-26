/*
 * Fills the shop with the groceries from a file, in the same way as an admin on the website:
 *   1. sign in   2. take the old gadgets out of sale   3. create, publish and fill the stock of every product
 *   4. connect the products that go well together, from matches.json
 *
 * It is safe to run it again: it continues where it stopped, and never adds a product twice.
 * It adds stock only for products that have none.
 * Start it with scripts\add-groceries.cmd (19 products) or scripts\add-more-groceries.cmd (200 more, to test search and pages)
 */
import { readFile } from "node:fs/promises";

const SHOP = "http://localhost:8088"; // the api-gateway
const FILE = process.argv[2] ?? "products.json";
const OLD_CATEGORIES = ["Laptops", "Phones", "Audio", "Monitors", "Keyboards and mice", "Chargers and hubs"];

let token = null;

async function main() {
  token = await signIn();
  const categories = await call("GET", "/api/admin/categories");
  const groceries = JSON.parse(await readFile(new URL(FILE, import.meta.url), "utf8"));

  // Check this first, so we change nothing if the shop is not ready
  for (const grocery of groceries) {
    if (!categories.some((category) => category.name === grocery.category)) {
      throw new Error(`There is no category "${grocery.category}". Start product-command-service again, it adds the categories.`);
    }
  }

  const products = await loadAllProducts();
  await retireGadgets(products);
  for (const grocery of groceries) {
    await addGrocery(grocery, products, categories);
  }
  if (FILE === "products.json") {
    await connectMatches(); // the pairs are only from this file
  }
  console.log("Done. Open http://localhost:5173");
}

async function signIn() {
  const { ADMIN_EMAIL, ADMIN_PASSWORD } = process.env; // from infra\.env, see add-groceries.cmd
  const answer = await call("POST", "/api/auth/login", { email: ADMIN_EMAIL, password: ADMIN_PASSWORD });
  return answer.accessToken;
}

async function loadAllProducts() {
  const all = [];
  let page = 0;
  let total;
  do {
    const answer = await call("GET", `/api/admin/products?size=100&page=${page}`);
    all.push(...answer.products);
    total = answer.total;
    page++;
  } while (page * 100 < total);
  return all;
}

/** "Retire" does not delete: old orders still show the product, but nobody can buy it. */
async function retireGadgets(products) {
  const gadgets = products.filter((product) => OLD_CATEGORIES.includes(product.category) && product.status === "PUBLISHED");
  for (const gadget of gadgets) {
    await call("POST", `/api/admin/products/${gadget.id}/retire`, { version: gadget.version });
    console.log(`Not for sale any more: ${gadget.name}`);
  }
}

async function addGrocery(grocery, products, categories) {
  let product = products.find((other) => other.sku === grocery.sku);

  if (!product) {
    const { sku, name, description, brand, price, attributes } = grocery;
    const categoryId = categories.find((category) => category.name === grocery.category).id;
    product = await call("POST", "/api/admin/products", { sku, name, description, brand, categoryId, price, attributes });
  }
  if (product.status === "DRAFT") {
    product = await call("POST", `/api/admin/products/${product.id}/publish`, { version: product.version });
  }
  const wasEmpty = await fillEmptyStock(product.id, grocery.stock);
  console.log(`${wasEmpty ? "Added" : "Already there"}: ${grocery.name}`);
}

/** Only if no product has a match yet. Otherwise we would bring back a match that the admin removed. */
async function connectMatches() {
  const pairs = JSON.parse(await readFile(new URL("matches.json", import.meta.url), "utf8"));
  const products = await loadAllProducts();
  const matchesOf = (sku) => `/api/admin/products/${products.find((product) => product.sku === sku).id}/matches`;

  for (const sku of new Set(pairs.flat())) {
    if ((await call("GET", matchesOf(sku))).length > 0) {
      console.log("Already there: products that go well together");
      return;
    }
  }
  for (const [sku, otherSku] of pairs) {
    const other = products.find((product) => product.sku === otherSku);
    await call("PUT", `${matchesOf(sku)}/${other.id}`);
  }
  console.log(`Added: ${pairs.length} pairs that go well together`);
}

/** Gives back true if we added stock. inventory-service hears about a new product through Kafka. This can take some seconds, so we wait for it. */
async function fillEmptyStock(productId, amount) {
  for (let seconds = 0; seconds < 60; seconds++) {
    const [stock] = await call("GET", `/api/admin/stock/products?productIds=${productId}`);
    if (stock) {
      if (stock.available + stock.reserved > 0) {
        return false;
      }
      if (amount === 0) {
        return true; // this product is sold out on purpose
      }
      await call("POST", `/api/admin/stock/${productId}/adjustments`, { change: amount, reason: "NEW_DELIVERY" });
      return true;
    }
    await wait(1000);
  }
  throw new Error("inventory-service does not know the new product. Did you run scripts\\register-connectors.cmd?");
}

function wait(milliseconds) {
  return new Promise((resolve) => setTimeout(resolve, milliseconds));
}

/** Sends one request and gives back the JSON answer. */
async function call(method, path, body) {
  const response = await fetch(SHOP + path, {
    method,
    headers: {
      "Content-Type": "application/json",
      ...(token && { Authorization: `Bearer ${token}` }),
    },
    body: body && JSON.stringify(body),
  });
  if (response.status === 429) {
    // Too many calls in a short time. The api-gateway allows 2 per second, so wait and try again
    await wait(1000);
    return call(method, path, body);
  }
  const answer = await response.json().catch(() => null); // some errors have no JSON
  if (!response.ok) {
    throw new Error(`${method} ${path}: ${response.status} ${answer?.detail ?? ""}`);
  }
  return answer;
}

main().catch((error) => {
  console.error(`Stopped. ${error.message}`);
  process.exitCode = 1;
});
