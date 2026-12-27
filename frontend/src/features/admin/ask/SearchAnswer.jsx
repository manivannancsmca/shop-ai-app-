import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { Loading } from "../../../shop/Loading.jsx";
import { useAdminList, useCustomers } from "../adminHooks.js";
import { CustomerAnswer, ProductAnswer } from "./ListAnswers.jsx";

/**
 * For only a name, like "rice" or "Ravi Kumar". We cannot know if it is a product or a customer, so we look in both.
 * A list with results asks once more for its data. That is one small extra call, but we can use the finished lists.
 */
export function SearchAnswer({ word }) {
  const products = useAdminList("/api/admin/products", new URLSearchParams({ q: word, size: 5 }));
  const customers = useCustomers(word, false, 0, 5, {});
  if (products.isPending || customers.isPending) return <Loading />;

  // "Priya" is a customer. Then we do not show papayas, which the search found as a typing mistake
  const hasExactName = [products, customers].some(({ data }) => data?.total > 0 && !data.correctedText);
  const isUseful = ({ data }) => data?.total > 0 && !(hasExactName && data.correctedText);
  const error = products.error ?? customers.error; // one service can be down, and the other list still helps

  if (!error && !isUseful(products) && !isUseful(customers)) {
    return <p className="chat-answer">I found no product and no customer with the name "{word}".</p>;
  }
  return (
    <>
      {isUseful(products) && <ProductAnswer word={word} />}
      {isUseful(customers) && <CustomerAnswer word={word} />}
      <ErrorMessage error={error} />
    </>
  );
}
