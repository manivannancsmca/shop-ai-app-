import { useOutlet } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { useAdminList } from "./adminHooks.js";
import { priceText } from "./ask/askTexts.js";
import { Badge } from "./Badge.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { TableHead } from "./TableHead.jsx";
import { ProductStock } from "./ProductStock.jsx";
import { PRODUCT_STATUS_TITLES, PRODUCT_STATUS_TONES } from "./productTexts.js";
import { PanelLink } from "./RoutePanel.jsx";
import { useWaitingTabs } from "./waitingTabs.js";

const TABS = [["", "All"], ...Object.entries(PRODUCT_STATUS_TITLES)];

const COLUMNS = [
  { title: "Product", sort: "name", kind: "text" },
  { title: "Category", sort: "category.name", kind: "text" },
  { title: "Price", sort: "price", kind: "number", className: "number" },
  { title: "Available", className: "number" },
  { title: "Reserved", className: "number" },
  { title: "Status", sort: "status", kind: "group" },
];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminProductsPage() {
  const panel = useOutlet(); // a product, or the form for a new one. See ProductPanel.jsx
  const address = useListAddress();
  const { text, status, page, size } = address;
  const filter = new URLSearchParams({ q: text, page, size, ...address.options });
  if (status) filter.set("status", status);
  // Ask Kadai opens this page with a price, for example ?maxPrice=149.99
  const [minPrice, maxPrice] = ["minPrice", "maxPrice"].map((name) => address.params.get(name));
  if (minPrice) filter.set("minPrice", minPrice);
  if (maxPrice) filter.set("maxPrice", maxPrice);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/products", filter);

  const tabs = useWaitingTabs(TABS, (tab) => `/admin/products?status=${tab}`);

  return (
    <div className="list-page">
      {panel ?? <title>Products | Kadai admin</title>}
      <div className="ai-head">
        <h1>Products</h1>
        <PanelLink className="button" to="/admin/products/new">
          Add product
        </PanelLink>
      </div>
      <ListBox name="Products" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={tabs}
        columns={COLUMNS} onlyPrice={priceText(minPrice && Number(minPrice), maxPrice && Number(maxPrice))}
        list={data} placeholder="Name, model number, brand or category" emptyText="There are no products here.">
        <ProductRows address={address} products={data?.products} isOld={isPlaceholderData} />
      </ListBox>
    </div>
  );
}

function ProductRows({ address, products, isOld }) {
  // Products and stock come from two services, so we put them together here
  const ids = products.map((product) => product.id).join(",");
  const { data: stock, error } = useAdminList("/api/admin/stock/products", `productIds=${ids}`);

  return (
    <>
      <ErrorMessage error={error} />
      {/* tabIndex: the keyboard can scroll the list */}
      <div className="table-box row-list product-list" tabIndex={0} role="group" aria-label="Products" aria-busy={isOld}>
        <table>
          <TableHead columns={COLUMNS} address={address} />
          <tbody>
            {products.map((product) => (
              // The link covers the row, so only a title on the row can show the texts that are cut
              <tr key={product.id} title={`${product.name}\n${product.sku}, ${product.brand}`}>
                <td>
                  <div className="product-cell">
                    <ProductPicture name={product.name} category={product.category} photoId={product.photoId} />
                    <div>
                      <PanelLink to={`/admin/products/${product.id}`}>{product.name}</PanelLink>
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
