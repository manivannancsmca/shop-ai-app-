import { STATUS_TITLES } from "./statusTexts.js";

const TONES = {
  STOCK_RESERVED: "warning", // the customer has to pay now
  CONFIRMED: "success",
  PACKED: "success",
  SHIPPED: "success",
  DELIVERED: "success",
  CANCELLED: "error",
};

export function StatusBadge({ status }) {
  const tone = TONES[status];
  return <span className={tone ? `badge badge-${tone}` : "badge"}>{STATUS_TITLES[status]}</span>;
}
