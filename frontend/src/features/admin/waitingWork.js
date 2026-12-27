import { useQueries } from "@tanstack/react-query";
import { adminListQuery } from "./adminHooks.js";

const WORK = [
  { list: "alerts", filter: "open=true", text: "Problems that are still there", icon: "alert" },
  { list: "orders", filter: "status=CONFIRMED", text: "Orders to pack", icon: "box" },
  { list: "orders", filter: "status=PACKED", text: "Orders to send", icon: "cart" },
  { list: "orders", filter: "status=SHIPPED", text: "Orders on their way", icon: "truck" },
  { list: "orders", filter: "status=REFUND_PENDING", text: "Refunds not finished", icon: "rupee" },
  { list: "orders/stuck", page: "orders", filter: "stuck=true", text: "Orders that are stuck", icon: "alert" },
  { list: "payments", filter: "status=UNKNOWN", text: "Payments without an answer", icon: "card" },
  { list: "returns", filter: "status=REQUESTED", text: "Returns to decide", icon: "return" },
  { list: "returns", filter: "status=ACCEPTED", text: "Returns on their way back", icon: "truck" },
  { list: "support-requests", page: "support", filter: "status=OPEN", text: "Questions to answer", icon: "question" },
  { list: "failed-messages", filter: "status=OPEN", text: "Messages that failed", icon: "repeat" },
  { list: "stock", filter: "low=true", text: "Products low or out of stock", icon: "shelf" },
  { list: "products", filter: "status=DRAFT", text: "Products not published yet", icon: "document" },
  { list: "ai/flagged-answers", page: "ai-safety", filter: "checked=false", text: "AI answers to check", icon: "shield" },
];

/**
 * The work that waits for the admin, for the dashboard and the bell. It is loaded again every minute.
 * We need only the number, so we ask for very short lists (size=1).
 * @returns {{text: string, icon: string, link: string, total: number | undefined, error: Error | null}[]}
 */
export function useWaitingWork() {
  const answers = useQueries({
    queries: WORK.map(({ list, filter }) => ({
      ...adminListQuery(`/api/admin/${list}`, `${filter}&size=1`),
      refetchInterval: 60_000,
    })),
  });
  // Most pages have the same name as their list in the API
  return WORK.map(({ list, page = list, filter, text, icon }, index) => ({
    text,
    icon,
    link: `/admin/${page}?${filter}`,
    total: answers[index].data?.total,
    error: answers[index].error,
  }));
}
