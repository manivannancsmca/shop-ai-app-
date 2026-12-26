import { useParams } from "react-router";
import { EditProduct } from "./EditProduct.jsx";
import { NewProduct } from "./NewProduct.jsx";
import { RoutePanel } from "./RoutePanel.jsx";

/** /admin/products/new and /admin/products/7: a panel over the product list. */
export function ProductPanel() {
  const { id } = useParams();
  return (
    <RoutePanel label={id === "new" ? "Add product" : "Product"} list="/admin/products">
      {(close) => (id === "new" ? <NewProduct close={close} /> : <EditProduct key={id} id={id} close={close} />)}
    </RoutePanel>
  );
}
