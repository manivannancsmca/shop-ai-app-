import { Link } from "react-router";
import { formatDate, formatDateTime, formatNumber, formatPrice } from "../../../shared/formatters.js";
import { ProductPicture } from "../../../shared/ProductPicture.jsx";
import { StatusBadge } from "../../orders/StatusBadge.jsx";
import { RETURN_TITLES } from "../../orders/statusTexts.js";
import { Stars } from "../../reviews/Stars.jsx";
import { SUPPORT_TITLES, SUPPORT_TONES } from "../../support/supportTexts.js";
import { useAdminList, useCustomers, useOrders, usePayments, useQuestions } from "../adminHooks.js";
import { AlertStatus } from "../AlertStatus.jsx";
import { BackupNote } from "../BackupNote.jsx";
import { Badge } from "../Badge.jsx";
import { CouponStatus } from "../CouponStatus.jsx";
import { today } from "../dashboard/period.js";
import { formatDay } from "../dashboard/texts.js";
import { DocumentStatus } from "../DocumentStatus.jsx";
import { findSubject } from "../failedTexts.js";
import { PaymentSums } from "../PaymentSums.jsx";
import { PAYMENT_TITLES, PAYMENT_TONES } from "../paymentTexts.js";
import { PRODUCT_STATUS_TITLES, PRODUCT_STATUS_TONES } from "../productTexts.js";
import { ReviewStatus } from "../ReviewStatus.jsx";
import { StockLevel } from "../StockLevel.jsx";
import { AnswerList } from "./AnswerList.jsx";
import { chooseDays, countText, daysText, priceText } from "./askTexts.js";

// One component for each list of the shop. They all get what our AI understood: status, word, from and to.

/** Removes the empty values, so the address of a list stays short. */
function toParams(values) {
  return new URLSearchParams(Object.entries(values).filter(([, value]) => value || value === 0));
}

/**
 * The prices and the order of a list. Without the empty values, because "null" in an address is an error.
 * @param {{minPrice?: number, maxPrice?: number, priceOrder?: string}} understood
 * @param {string} column the column with the price
 */
function choosePrices({ minPrice, maxPrice, priceOrder }, column) {
  const sort = priceOrder && { sort: column, ...(priceOrder === "MOST_EXPENSIVE" && { desc: true }) };
  return { ...(minPrice != null && { minPrice }), ...(maxPrice != null && { maxPrice }), ...sort };
}

function OrderNote({ priceOrder, total }) {
  return priceOrder && total > 1 && <p>The {priceOrder === "CHEAPEST" ? "cheapest" : "most expensive"} ones are first.</p>;
}

/** joinTexts("above ₹500", undefined) -> "above ₹500" */
function joinTexts(...texts) {
  return texts.filter(Boolean).join(" ");
}

const ORDER_WHAT = {
  STOCK_RESERVED: "waiting for the payment",
  CONFIRMED: "to pack",
  PACKED: "that are packed",
  SHIPPED: "on their way",
  DELIVERED: "that arrived",
  CANCELLED: "that were cancelled",
  REFUND_PENDING: "with a refund that is not finished",
  REFUNDED: "with a refund",
  STUCK: "that are stuck",
};

export function OrderAnswer({ status, word, from, to, onForgetWord, ...price }) {
  const isStuck = status === "STUCK";
  const days = chooseDays(from, to, status);
  const options = isStuck ? {} : { ...days, ...choosePrices(price, "total") }; // the stuck orders are a list without filters
  const answer = useOrders({ text: word, status: isStuck ? "" : (status ?? ""), isStuck, page: 0, size: 5, options });
  const link = `/admin/orders?${toParams(isStuck ? { stuck: "true" } : { q: word, status, ...options })}`;
  const rows = answer.data?.orders.map((order) => ({
    id: order.id,
    title: order.orderNumber,
    to: `/admin/orders/${order.id}`,
    text: `${order.address.fullName}, ${formatDateTime(order.placedAt)}`,
    end: formatPrice(order.total, order.currency),
    badge: <StatusBadge status={order.status} />,
  }));
  return (
    <AnswerList answer={answer} rows={rows} names={["order", "orders"]}
      what={joinTexts(priceText(options.minPrice, options.maxPrice), ORDER_WHAT[status])} word={word}
      onForgetWord={onForgetWord} asked={from} days={days} link={link}>
      <OrderNote priceOrder={!isStuck && price.priceOrder} total={answer.data?.total} />
    </AnswerList>
  );
}

const RETURN_WHAT = {
  REQUESTED: "that you must decide",
  ACCEPTED: "on their way back",
  REFUND_PENDING: "with a refund that is not finished",
  REFUNDED: "with a refund",
  REFUSED: "that we refused",
};

/** This list knows only the day of the last change. That is not "returns of last week", so it has all days. */
export function ReturnAnswer({ status, word, from, onForgetWord, ...price }) {
  const filter = { q: word, status, ...choosePrices(price, "refundAmount") };
  const answer = useAdminList("/api/admin/returns", toParams({ ...filter, size: 5 }));
  const rows = answer.data?.returns.map((orderReturn) => ({
    id: orderReturn.id,
    title: `${orderReturn.quantity} × ${orderReturn.productName}`,
    to: `/admin/orders/${orderReturn.orderId}`,
    text: `${orderReturn.returnNumber}: ${orderReturn.reason}`,
    end: formatPrice(orderReturn.refundAmount, orderReturn.currency),
    badge: <Badge>{RETURN_TITLES[orderReturn.status]}</Badge>,
  }));
  return (
    <AnswerList answer={answer} rows={rows} names={["return", "returns"]}
      what={joinTexts(priceText(price.minPrice, price.maxPrice), RETURN_WHAT[status])} word={word}
      onForgetWord={onForgetWord} asked={from} link={`/admin/returns?${toParams(filter)}`}>
      <OrderNote priceOrder={price.priceOrder} total={answer.data?.total} />
    </AnswerList>
  );
}

const PAYMENT_WHAT = {
  UNKNOWN: "without an answer from the payment company",
  FAILED: "that failed",
  CANCELLED: "that were cancelled",
  REFUND_PENDING: "with a refund that is not finished",
  REFUNDED: "that we sent back",
};

export function PaymentAnswer({ status, word, from, to, onForgetWord, ...price }) {
  const days = chooseDays(from, to, status);
  const options = { ...days, ...choosePrices(price, "amount") };
  const filter = { text: word, status, customerId: null, options };
  const answer = usePayments({ ...filter, page: 0, size: 5 }, () => false);
  const customerOf = (payment) => answer.data.customers.find((customer) => customer.id === payment.customerId);
  const rows = answer.data?.payments.map((payment) => ({
    id: payment.id,
    title: `KD-${payment.orderId}`,
    to: `/admin/orders/${payment.orderId}`,
    text: [customerOf(payment)?.fullName, payment.startedAt ? formatDateTime(payment.startedAt) : "Not opened"]
      .filter(Boolean).join(", "),
    end: formatPrice(payment.amount, payment.currency),
    badge: <Badge tone={PAYMENT_TONES[payment.status]}>{PAYMENT_TITLES[payment.status]}</Badge>,
  }));
  return (
    <AnswerList answer={answer} rows={rows} names={["payment", "payments"]}
      what={joinTexts(priceText(price.minPrice, price.maxPrice), PAYMENT_WHAT[status])} word={word}
      onForgetWord={onForgetWord} asked={from} days={days} link={`/admin/payments?${toParams({ q: word, status, ...options })}`}>
      <OrderNote priceOrder={price.priceOrder} total={answer.data?.total} />
      {answer.data?.similar && <p>Nobody has exactly this name. These customers have a similar one.</p>}
      {word && answer.data?.simple && <p>The full search is not ready, so I cannot find names now.</p>}
      <PaymentSums filter={filter} isRefundOpen={false} />
    </AnswerList>
  );
}

export function StockAnswer({ status, word, onForgetWord }) {
  // "Is the milk sold out?" asks for the milk, so we show it even if there is enough
  const low = status === "LOW" && !word ? "true" : "";
  const filter = { q: word, low };
  const answer = useAdminList("/api/admin/stock", toParams({ ...filter, size: 5 }));
  const rows = answer.data?.stock.map((item) => ({
    id: item.productId,
    title: item.name,
    to: `/admin/products/${item.productId}`,
    text: item.reserved > 0 ? `${formatNumber(item.reserved)} more are reserved for orders` : item.sku,
    end: `${formatNumber(item.available)} left`,
    badge: <StockLevel available={item.available} />,
    picture: <ProductPicture name={item.name} />,
  }));
  return (
    <AnswerList answer={answer} rows={rows} names={["product", "products"]} what={low ? "low or out of stock" : "in the stock list"}
      word={word} onForgetWord={onForgetWord} link={`/admin/stock?${toParams(filter)}`} />
  );
}

const PRODUCT_WHAT = {
  DRAFT: "that customers cannot see yet",
  PUBLISHED: "that customers can see",
  RETIRED: "that we no longer sell",
};

export function ProductAnswer({ status, word, minPrice, maxPrice, priceOrder, onForgetWord }) {
  const order = priceOrder && { sort: "price", desc: priceOrder === "MOST_EXPENSIVE" && "true" };
  const filter = { q: word, status, minPrice, maxPrice, ...order };
  const answer = useAdminList("/api/admin/products", toParams({ ...filter, size: 5 }));
  const rows = answer.data?.products.map((product) => ({
    id: product.id,
    title: product.name,
    to: `/admin/products/${product.id}`,
    text: [product.sku, product.attributes?.Pack].filter(Boolean).join(", "), // "GRO-5001, 1 kg"
    end: formatPrice(product.price, product.currency),
    badge: <Badge tone={PRODUCT_STATUS_TONES[product.status]}>{PRODUCT_STATUS_TITLES[product.status]}</Badge>,
    picture: <ProductPicture name={product.name} category={product.category} photoId={product.photoId} />,
  }));
  return (
    <AnswerList answer={answer} rows={rows} names={["product", "products"]} 
      what={[PRODUCT_WHAT[status], priceText(minPrice, maxPrice)].filter(Boolean).join(" ")} word={word}
      onForgetWord={onForgetWord} link={`/admin/products?${toParams(filter)}`}>
      {order && answer.data?.total > 1 && <p>The {order.desc ? "most expensive" : "cheapest"} ones are first.</p>}
    </AnswerList>
  );
}

export function CouponAnswer({ word, onForgetWord }) {
  const answer = useAdminList("/api/admin/coupons", toParams({ q: word, size: 5 }));
  const rows = answer.data?.coupons.map((coupon) => ({
    id: coupon.id,
    title: coupon.code,
    to: `/admin/coupons?q=${encodeURIComponent(coupon.code)}`,
    text: `Used ${formatNumber(coupon.uses)} of ${formatNumber(coupon.maxUses)} times, until ${formatDate(coupon.lastDay)}`,
    end: coupon.percent ? `${coupon.percent}%` : formatPrice(coupon.amount),
    badge: <CouponStatus coupon={coupon} />,
  }));
  return (
    <AnswerList answer={answer} rows={rows} names={["coupon", "coupons"]} word={word} onForgetWord={onForgetWord}
      link={`/admin/coupons?${toParams({ q: word })}`} />
  );
}

export function CustomerAnswer({ status, word, from, to, onForgetWord }) {
  const isBlocked = status === "BLOCKED";
  const days = chooseDays(from, to, status);
  const answer = useCustomers(word, isBlocked, 0, 5, days);
  const rows = answer.data?.customers.map((customer) => ({
    id: customer.id,
    title: customer.fullName,
    to: `/admin/customers/${customer.id}`,
    text: customer.email,
    badge: customer.blockedAt && <Badge tone="error">Blocked</Badge>,
  }));
  return (
    <AnswerList answer={answer} rows={rows} names={["customer", "customers"]} what={isBlocked ? "that you blocked" : days.from && "who registered"}
      word={word} onForgetWord={onForgetWord} asked={from} days={days}
      link={`/admin/customers?${toParams({ q: word, blocked: isBlocked && "true", ...days })}`} />
  );
}

export function QuestionAnswer({ status, from, to }) {
  const days = chooseDays(from, to, status);
  const answer = useQuestions({ text: "", status: status ?? "", page: 0, size: 5, options: days });
  const rows = answer.data?.requests.map((question) => ({
    id: question.id,
    title: question.text,
    to: `/admin/support?q=${encodeURIComponent(question.number)}`,
    text: `${question.number}, ${formatDateTime(question.createdAt)}`,
    badge: <Badge tone={SUPPORT_TONES[question.status]}>{SUPPORT_TITLES[question.status]}</Badge>,
  }));
  return (
    <AnswerList answer={answer} rows={rows} names={["question", "questions"]}
      what={status ? "waiting for an answer" : "from customers"} asked={from} days={days}
      link={`/admin/support?${toParams({ status, ...days })}`} />
  );
}

export function ReviewAnswer(props) {
  return props.status === "BAD" ? <BadReviews {...props} /> : <NewestReviews {...props} />;
}

function NewestReviews({ status, word, from, to, onForgetWord }) {
  const days = chooseDays(from, to, status);
  const filter = { q: word, status, ...days };
  const answer = useAdminList("/api/admin/reviews", toParams({ ...filter, size: 5 }));
  return (
    <AnswerList answer={answer} rows={answer.data?.reviews.map(toReviewRow)} names={["review", "reviews"]}
      what={status ? "that customers cannot see" : ""} word={word}
      onForgetWord={onForgetWord} asked={from} days={days} link={`/admin/reviews?${toParams(filter)}`} />
  );
}

/** The server has no filter for the stars, so we look at the newest 100 reviews. */
function BadReviews({ word, from, to, onForgetWord }) {
  const filter = { q: word, from, to };
  const { data, error } = useAdminList("/api/admin/reviews", toParams({ ...filter, size: 100 }));
  const bad = data?.reviews.filter((review) => review.rating <= 2);
  return (
    <AnswerList answer={{ data: bad && { total: bad.length }, error }} rows={bad?.map(toReviewRow)}
      names={["review", "reviews"]} what="with only 1 or 2 stars" word={word} onForgetWord={onForgetWord}
      days={filter} link={`/admin/reviews?${toParams(filter)}`}>
      {data?.total > 100 && <p className="quiet">I looked at the newest 100 reviews.</p>}
    </AnswerList>
  );
}

function toReviewRow(review) {
  return {
    id: review.id,
    title: review.productName,
    to: `/admin/reviews?q=${encodeURIComponent(review.productName)}`,
    text: review.text || "The customer deleted the text.",
    end: <Stars rating={review.rating} />,
    badge: review.status === "HIDDEN" && <ReviewStatus status={review.status} />,
  };
}

/** From today on. An earlier day in the question does not help here. */
export function DeliveryAnswer({ from, to }) {
  const answer = useAdminList("/api/admin/delivery-times/booked");
  const hasDays = Boolean(from) && from >= today();
  const booked = answer.data?.booked.filter(({ day }) => !hasDays || (day >= from && day <= to));
  const orders = booked?.reduce((sum, time) => sum + time.orders, 0);
  const rows = booked?.map(({ windowId, day, city, time, orders: count, maxOrders }) => ({
    id: `${day} ${windowId}`,
    title: `${city}, ${time}`,
    to: `/admin/orders?${new URLSearchParams({ window: windowId, day, time: `${city}, ${time}` })}`,
    text: formatDay(day),
    end: `${count} of ${maxOrders}`,
    badge: count >= maxOrders && <Badge tone="warning">Full</Badge>,
  }));
  return (
    <AnswerList answer={{ data: booked && { total: booked.length }, error: answer.error }} rows={rows}
      names={["delivery time", "delivery times"]}
      what={`with orders ${hasDays ? daysText({ from, to }, today()) : "from today on"}`} link="/admin/delivery">
      {orders > 0 && <p>{countText(orders, ["order", "orders"], "to bring")}</p>}
      <p className="quiet">
        Our own team brings orders only in some cities. <Link to="/admin/delivery">See all times and weekdays</Link>
      </p>
    </AnswerList>
  );
}

export function AlertAnswer() {
  const answer = useAdminList("/api/admin/alerts", "open=true&size=5");
  const rows = answer.data?.alerts.map((alert) => ({
    id: alert.id,
    title: alert.title,
    to: alert.page,
    text: `${alert.text} Since ${formatDateTime(alert.startedAt)}.`,
    badge: <AlertStatus alert={alert} />,
  }));
  return (
    <AnswerList answer={answer} rows={rows} names={["problem", "problems"]} what="in the shop now" link="/admin/alerts">
      <BackupNote />
    </AnswerList>
  );
}

export function MessageAnswer() {
  const answer = useAdminList("/api/admin/failed-messages", "status=OPEN&size=5");
  const rows = answer.data?.messages.map((message) => ({
    id: message.id,
    title: message.eventType,
    to: findSubject(message)?.page,
    text: `${message.service}: ${message.problem}`,
    end: findSubject(message)?.text,
  }));
  return (
    <AnswerList answer={answer} rows={rows} names={["message", "messages"]} what="that failed and wait for you"
      link="/admin/failed-messages?status=OPEN" />
  );
}

export function DocumentAnswer() {
  const { data, error } = useAdminList("/api/admin/knowledge/documents");
  // The documents that customers cannot read come first
  const documents = data?.toSorted((a, b) => (a.publishedVersion ? 1 : 0) - (b.publishedVersion ? 1 : 0));
  const rows = documents?.map((document) => ({
    id: document.id,
    title: document.title,
    to: `/admin/documents/${document.id}`,
    badge: <DocumentStatus document={document} />,
  }));
  return (
    <AnswerList answer={{ data: documents && { total: documents.length }, error }} rows={rows}
      names={["help document", "help documents"]} link="/admin/documents" />
  );
}
