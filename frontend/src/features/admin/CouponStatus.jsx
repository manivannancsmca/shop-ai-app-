import { formatDate } from "../../shared/formatters.js";
import { Badge } from "./Badge.jsx";
import { today } from "./dashboard/period.js";

export function CouponStatus({ coupon }) {
  const text = statusText(coupon);
  return <Badge tone={text === "Active" ? "success" : undefined}>{text}</Badge>;
}

function statusText(coupon) {
  if (!coupon.active) {
    return "Stopped";
  }
  if (coupon.lastDay < today()) {
    return "Ended";
  }
  if (coupon.firstDay > today()) { // also false if there is no first day
    return `Starts on ${formatDate(coupon.firstDay)}`;
  }
  return coupon.uses >= coupon.maxUses ? "Used up" : "Active";
}
