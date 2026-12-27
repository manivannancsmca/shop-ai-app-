import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatNumber, formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { StatusBadge } from "../orders/StatusBadge.jsx";
import { useAdminList, useCustomers, useOrders } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { PRODUCT_STATUS_TITLES, PRODUCT_STATUS_TONES } from "./productTexts.js";

/**
 * The answer of the search box at the top. Products, customers and orders come from three services.
 * On a big screen the page is as high as the window, and only the lists in the cards scroll.
 */
export function AdminSearchPage() {
  const [params] = useSearchParams();
  const text = (params.get("q") ?? "").trim();
  return (
    <div className="list-page">
      <title>Search | Kadai admin</title>
      <div className="ai-head">
        <div>
          <h1>Search</h1>
          <p className="quiet ai-note search-text">
            {text ? `This is what we found for "${text}".` : "Write a word into the search box at the top."}
          </p>
        </div>
      </div>
      {text && (
        <div className="search-cards">
          <FoundProducts text={text} />
          <FoundCustomers text={text} />
          <FoundOrders text={text} />
        </div>
      )}
    </div>
  );
}

function FoundProducts({ text }) {
  const answer = useAdminList("/api/admin/products", new URLSearchParams({ q: text }));
  return (
    <FoundCard title="Products" list="/admin/products" text={text} answer={answer}>
      {answer.data?.products.map((product) => (
        <li key={product.id}>
          <ProductPicture name={product.name} category={product.category} photoId={product.photoId} />
          <div>
            <FoundLink to={`/admin/products/${product.id}`} text={text}>{product.name}</FoundLink>
            <p className="quiet">{product.sku}</p>
          </div>
          <div className="found-end">
            <strong>{formatPrice(product.price, product.currency)}</strong>
            <Badge tone={PRODUCT_STATUS_TONES[product.status]}>{PRODUCT_STATUS_TITLES[product.status]}</Badge>
          </div>
        </li>
      ))}
    </FoundCard>
  );
}

function FoundCustomers({ text }) {
  const answer = useCustomers(text, false, 0);
  return (
    <FoundCard title="Customers" list="/admin/customers" text={text} answer={answer}>
      {answer.data?.customers.map((customer) => (
        <li key={customer.id}>
          <span className="avatar" aria-hidden="true">
            {[...customer.fullName.trim()][0]?.toUpperCase()}
          </span>
          <div>
            <FoundLink to={`/admin/customers/${customer.id}`} text={text}>{customer.fullName}</FoundLink>
            <p className="quiet">{customer.email}</p>
          </div>
          {customer.blockedAt && (
            <div className="found-end">
              <Badge tone="error">Blocked</Badge>
            </div>
          )}
        </li>
      ))}
    </FoundCard>
  );
}

function FoundOrders({ text }) {
  const answer = useOrders({ text, status: "", isStuck: false, page: 0, size: 20 });
  return (
    <FoundCard title="Orders" list="/admin/orders" text={text} answer={answer}>
      {answer.data?.orders.map((order) => (
        <li key={order.id}>
          <div>
            <FoundLink to={`/admin/orders/${order.id}`} text={text}>{order.orderNumber}</FoundLink>
            <p className="quiet">{order.address.fullName}</p>
          </div>
          <div className="found-end">
            <strong>{formatPrice(order.total, order.currency)}</strong>
            <StatusBadge status={order.status} />
          </div>
        </li>
      ))}
    </FoundCard>
  );
}

/** One service can be down, and the other cards still work. */
function FoundCard({ title, list, text, answer: { data, error, isPlaceholderData }, children }) {
  const name = title.toLowerCase();
  return (
    <section className="card" aria-busy={isPlaceholderData}>
      <header>
        <h2>
          {title} {data && <span className="found-count">{formatNumber(data.total)}{data.hasMore && "+"}</span>}
        </h2>
        {data?.total > 0 && (
          <Link className="more-link" to={`${list}?q=${encodeURIComponent(text)}`} aria-label={`View all ${name}`}>
            View all <Icon name="arrow" />
          </Link>
        )}
      </header>
      <ErrorMessage error={error} />
      {!data && !error && <Loading shape="lines" />}
      {data?.correctedText && (
        <p className="quiet found-corrected">
          Nothing has these words. This is what we found for{" "}
          <Link to={`/admin/search?q=${encodeURIComponent(data.correctedText)}`}>{data.correctedText}</Link>.
        </p>
      )}
      {data?.total === 0 && <p className="quiet found-nothing">We found no {name}.</p>}
      {data?.total > 0 && (
        // tabIndex: the keyboard can scroll the list. key: a new search starts at the top
        <div key={text} className="found-list" tabIndex={0} role="group" aria-label={title}>
          <ul>{children}</ul>
        </div>
      )}
    </section>
  );
}

/** Opens the slide window over the list with the same search. "fromList": closing it leads back to this page. */
function FoundLink({ to, text, children }) {
  return (
    <Link to={`${to}?q=${encodeURIComponent(text)}`} state={{ fromList: true }}>
      {children}
    </Link>
  );
}
