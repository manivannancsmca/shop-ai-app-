import { useLocation, useNavigate, useParams } from "react-router";
import { EditProduct } from "./EditProduct.jsx";
import { NewProduct } from "./NewProduct.jsx";
import { SidePanel } from "./SidePanel.jsx";

/** /admin/products/new and /admin/products/7: a panel over the product list. It has an address, so other pages can link to it. */
export function ProductPanel() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { search, state } = useLocation();

  function showList() {
    if (state?.fromList) navigate(-1); // the same as the back button
    else navigate({ pathname: "/admin/products", search }, { replace: true, preventScrollReset: true });
  }

  return (
    <SidePanel label={id === "new" ? "Add product" : "Product"} onClosed={showList}>
      {(close) => (id === "new" ? <NewProduct close={close} /> : <EditProduct key={id} id={id} close={close} />)}
    </SidePanel>
  );
}
