import { Link, useLocation, useOutlet } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";
import { ProductStock } from "./ProductStock.jsx";
import { PRODUCT_STATUS_TITLES, PRODUCT_STATUS_TONES } from "./productTexts.js";
import { useWaitingTabs } from "./waitingTabs.jsx";

const TABS = [["", "All"], ...Object.entries(PRODUCT_STATUS_TITLES)];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminProductsPage() {
  const panel = useOutlet(); // a product, or the form for a new one. See ProductPanel.jsx
  const { params, text, status, page, size, change, clear } = useListAddress();
  const filter = new URLSearchParams({ q: text, page, size });
  if (status) filter.set("status", status);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/products", filter);

  const tabs = useWaitingTabs(TABS, (tab) => `/admin/products?status=${tab}`);

  return (
    <div className="list-page">
      {panel ?? <title>Products | Kadai admin</title>}
      <div className="ai-head">
        <h1>Products</h1>
        <ListSearch name="Products" placeholder="Name, model number, brand or category" text={text}
          onSearch={(q) => change({ q }, { replace: true })} />
        <PanelLink className="button" id="new">
          Add product
        </PanelLink>
      </div>
      <section className="card list-box">
        <div className="list-tools only-tabs">
          <ListTabs tabs={tabs} chosen={status} onChoose={(tab) => change({ status: tab })} />
        </div>
        <ErrorMessage error={error} />
        <p className="visually-hidden" role="status">
          {data && !isPlaceholderData && `${data.total} products found`}
        </p>
        {data?.products.length > 0 && (
          <ProductRows key={params.toString()} products={data.products} isOld={isPlaceholderData} />
        )}
        {data?.products.length === 0 && !isPlaceholderData && (
          <div className="list-message">
            <p>{text ? `We found no products for "${text}".` : "There are no products here."}</p>
            {(text || status || params.has("page")) && (
              <button className="button button-white" onClick={clear}>
                Show all products
              </button>
            )}
          </div>
        )}
        {data?.products.length > 0 && (
          <PageNumbers list={data} onPage={(number) => change({ page: number })}
            onSize={(rows) => change({ size: rows })} />
        )}
      </section>
    </div>
  );
}

/** Opens the panel. The search, the tab and the page of the list stay in the address, and the list does not move. */
function PanelLink({ id, ...props }) {
  const { search } = useLocation();
  return <Link to={{ pathname: `/admin/products/${id}`, search }} state={{ fromList: true }} preventScrollReset {...props} />;
}

function ProductRows({ products, isOld }) {
  // Products and stock come from two services, so we put them together here
  const ids = products.map((product) => product.id).join(",");
  const { data: stock, error } = useAdminList("/api/admin/stock/products", `productIds=${ids}`);

  return (
    <>
      <ErrorMessage error={error} />
      {/* tabIndex: the keyboard can scroll the list */}
      <div className="table-box row-list product-list" tabIndex={0} role="group" aria-label="Products" aria-busy={isOld}>
        <table>
          <thead>
            <tr>
              <th>Product</th>
              <th>Category</th>
              <th className="number">Price</th>
              <th className="number">Available</th>
              <th className="number">Reserved</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {products.map((product) => (
              // The link covers the row, so only a title on the row can show the texts that are cut
              <tr key={product.id} title={`${product.name}\n${product.sku}, ${product.brand}`}>
                <td>
                  <div className="product-cell">
                    <ProductPicture name={product.name} category={product.category} photoId={product.photoId} />
                    <div>
                      <PanelLink id={product.id}>{product.name}</PanelLink>
                      <p className="quiet">{product.sku}</p>
                    </div>
                  </div>
                </td>
                <td>
                  {product.category}
                  <p className="quiet">{product.brand}</p>
                </td>
                <td className="number">{formatPrice(product.price, product.currency)}</td>
                <ProductStock item={stock?.find((item) => item.productId === product.id)} />
                <td>
                  <Badge tone={PRODUCT_STATUS_TONES[product.status]}>{PRODUCT_STATUS_TITLES[product.status]}</Badge>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}
