import { Link } from "react-router";
import { Loading } from "../../../shop/Loading.jsx";
import { useCustomers } from "../adminHooks.js";
import { HELP, withoutCustomer } from "./askTexts.js";
import {
  AlertAnswer, CouponAnswer, CustomerAnswer, DeliveryAnswer, DocumentAnswer, MessageAnswer, OrderAnswer, PaymentAnswer,
  ProductAnswer, QuestionAnswer, ReturnAnswer, ReviewAnswer, StockAnswer,
} from "./ListAnswers.jsx";
import {
  AiAnswer, BestSellerAnswer, OneOrderAnswer, SalesAnswer, TodoAnswer, VisitorAnswer,
} from "./NumberAnswers.jsx";
import { SearchAnswer } from "./SearchAnswer.jsx";

const ANSWERS = {
  SALES: SalesAnswer,
  BEST_SELLERS: BestSellerAnswer,
  VISITORS: VisitorAnswer,
  TODO: TodoAnswer,
  ORDER: OneOrderAnswer,
  ORDERS: OrderAnswer,
  RETURNS: ReturnAnswer,
  PAYMENTS: PaymentAnswer,
  STOCK: StockAnswer,
  PRODUCTS: ProductAnswer,
  COUPONS: CouponAnswer,
  CUSTOMERS: CustomerAnswer,
  QUESTIONS: QuestionAnswer,
  REVIEWS: ReviewAnswer,
  DELIVERY: DeliveryAnswer,
  ALERTS: AlertAnswer,
  MESSAGES: MessageAnswer,
  AI: AiAnswer,
  DOCUMENTS: DocumentAnswer,
  SEARCH: SearchAnswer,
};

/**
 * Our AI only understood the question. Every number and every name here comes from the shop, with the login of the admin.
 * @param {{understood: object, onForgetWord: () => void}} props understood: see AdminQuestion.java
 */
export function ShopAnswer({ understood, onForgetWord }) {
  const { topic, sure, howTo, word, minPrice, maxPrice, unusedNumber } = understood;
  const canFilterPrice = ["PRODUCTS", "ORDERS", "PAYMENTS", "RETURNS"].includes(topic) && understood.status !== "STUCK";
  const hasPrice = minPrice != null || maxPrice != null;
  if (!sure) {
    return <p className="chat-answer">I am not sure what you mean. I know only this shop. What do you want to see?</p>;
  }
  if (topic === "OTHER") {
    return <p className="chat-answer">I can only answer questions about this shop, for example about sales, orders or the stock.</p>;
  }
  const Answer = word && withoutCustomer(word) !== word ? AnswerForName : ANSWERS[topic];
  return (
    <>
      {howTo && <Help topic={topic} />}
      {(!howTo || word) && <Answer {...understood} onForgetWord={onForgetWord} />}
      {hasPrice && !howTo && !canFilterPrice && (
        <p className="quiet">I cannot filter this by price. This answer has all prices.</p>
      )}
      {unusedNumber && <p className="quiet">I could not use "{unusedNumber}". This answer does not look at it.</p>}
    </>
  );
}

/** "test customer" can be a full name, but "ravi customer" means the customer Ravi. So we look if the full name exists. */
function AnswerForName({ word, ...understood }) {
  const customers = useCustomers(word, false, 0, 5, {});
  if (customers.isPending) return <Loading />;

  const Answer = ANSWERS[understood.topic];
  return <Answer {...understood} word={customers.data?.total > 0 ? word : withoutCustomer(word)} />;
}

function Help({ topic }) {
  const { text, link, page } = HELP[topic];
  return (
    <>
      <p className="chat-answer">I cannot change anything, but you can. {text}</p>
      <p className="ask-links">
        <Link to={link}>Open "{page}"</Link>
      </p>
    </>
  );
}
