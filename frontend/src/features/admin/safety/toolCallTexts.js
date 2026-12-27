/** What the admin reads for each tool. The names come from capabilities.yml in commerce-mcp-server. */
export const TOOL_TITLES = {
  find_products: "Looked for products",
  find_matching_products: "Looked what goes well together",
  get_product_reviews: "Read reviews",
  get_my_orders: "Read the orders of the customer",
  get_my_returns: "Read the returns of the customer",
  prepare_order: "Prepared an order",
};

export const RESULTS = {
  OK: { tone: "success", text: "Worked" },
  FAILED: { tone: "warning", text: "Failed" },
  DENIED: { tone: "error", text: "Not allowed" },
};
