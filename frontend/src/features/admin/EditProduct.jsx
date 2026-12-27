import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { DeleteButton } from "../../shop/DeleteButton.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useAdminProduct, useIsInSearch, useProductChange } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { DetailsFields, readDetails } from "./DetailsFields.jsx";
import { ExtraPhotosBox } from "./ExtraPhotosBox.jsx";
import { MatchBox } from "./MatchBox.jsx";
import { PRODUCT_STATUS_TITLES, PRODUCT_STATUS_TONES } from "./productTexts.js";
import { shrinkPhoto } from "./shrinkPhoto.js";
import { markSaved, markUnsaved, PanelHead } from "./SidePanel.jsx";

/**
 * Details, price and status are three separate changes on the server, so there are three small forms.
 * Each one sends the version of the product. If another admin was faster, the server refuses our change.
 */
export function EditProduct({ id, close }) {
  const { data: product, error } = useAdminProduct(id);

  return (
    <>
      <title>{`${product?.name ?? "Product"} | Kadai admin`}</title>
      <PanelHead title={product?.name ?? "Product"} close={close}>
        {product && (
          <p className="quiet">
            {product.sku} <Badge tone={PRODUCT_STATUS_TONES[product.status]}>{PRODUCT_STATUS_TITLES[product.status]}</Badge>
          </p>
        )}
      </PanelHead>
      <div className="panel-body">
        {!product && (error ? <ErrorMessage error={error} /> : <Loading shape="text" />)}
        {product && (
          // A retired product cannot be changed
          <fieldset className="product-edit" disabled={product.status === "RETIRED"}>
            <StatusBox product={product} />
            <PhotoBox product={product} />
            <ExtraPhotosBox product={product} />
            <PriceForm product={product} />
            <DetailsForm product={product} />
            <MatchBox product={product} />
          </fieldset>
        )}
      </div>
    </>
  );
}

function DetailsForm({ product }) {
  const [textError, setTextError] = useState(null);
  const save = useProductChange("PUT", product);

  function submit(event) {
    event.preventDefault();
    const form = event.target;
    try {
      const details = readDetails(new FormData(form));
      save.mutate({ version: product.version, ...details }, { onSuccess: () => markSaved(form) });
      setTextError(null);
    } catch (error) {
      setTextError(error); // a wrong line in the specifications
    }
  }

  return (
    <form className="panel-box product-details" onSubmit={submit} onInput={markUnsaved}>
      <h3>Details</h3>
      <div className="panel-fields">
        <DetailsFields product={product} errors={save.error?.fieldErrors} />
      </div>
      <Result change={save} error={textError} />
      <button className="button" disabled={save.isPending}>
        Save details
      </button>
    </form>
  );
}

function PriceForm({ product }) {
  const save = useProductChange("PUT", product, "/price");

  function submit(event) {
    event.preventDefault();
    const form = event.target;
    const price = Number(new FormData(form).get("price"));
    save.mutate({ version: product.version, price }, { onSuccess: () => markSaved(form) });
  }

  return (
    <form className="panel-box" onSubmit={submit} onInput={markUnsaved}>
      <h3>Price</h3>
      <Field label="Price in rupees, tax included" name="price" type="number" min="0.01" step="0.01"
        defaultValue={product.price} error={save.error?.fieldErrors?.price} />
      <Result change={save} />
      <button className="button" disabled={save.isPending}>
        Save price
      </button>
      <p className="quiet">Checkout uses the new price at once. Search shows it a few seconds later.</p>
    </form>
  );
}

function PhotoBox({ product }) {
  const [fileError, setFileError] = useState(null);
  const save = useProductChange("PUT", product, `/photo?version=${product.version}`);
  const remove = useProductChange("DELETE", product, `/photo?version=${product.version}`);
  const isBusy = save.isPending || remove.isPending;

  async function upload(event) {
    const input = event.target;
    remove.reset(); // forget the result of an older click
    try {
      const form = new FormData();
      form.append("file", await shrinkPhoto(input.files[0]), "photo.jpg");
      setFileError(null);
      save.mutate(form);
    } catch (error) {
      setFileError(error);
    }
    input.value = ""; // so the admin can choose the same file again
  }

  return (
    <div className="panel-box photo-box">
      <h3>Photo</h3>
      <ProductPicture name={product.name} category={product.category} photoId={product.photoId} />
      {!product.photoId && <p className="quiet">There is no photo yet, so customers see this drawing.</p>}
      <Field label={product.photoId ? "Choose another photo" : "Choose a photo"} type="file"
        accept="image/jpeg,image/png,image/webp" required={false} disabled={isBusy} onChange={upload} />
      {isBusy && <p role="status">Saving...</p>}
      <Result change={remove.error ? remove : save} error={fileError} />
      {product.photoId && (
        <DeleteButton disabled={isBusy} onClick={() => remove.mutate()}>
          Remove photo
        </DeleteButton>
      )}
    </div>
  );
}

function StatusBox({ product }) {
  const publish = useProductChange("POST", product, "/publish");
  const retire = useProductChange("POST", product, "/retire");

  function askToRetire() {
    if (window.confirm(`Stop selling ${product.name}? You cannot undo this.`)) {
      retire.mutate({ version: product.version });
    }
  }

  return (
    <div className="panel-box status-box">
      {product.status === "DRAFT" && (
        <>
          <p>Customers cannot see it yet. Save your changes before you publish.</p>
          <ErrorWithReload error={publish.error} />
          <button className="button" disabled={publish.isPending} onClick={() => publish.mutate({ version: product.version })}>
            Publish
          </button>
        </>
      )}
      {product.status === "PUBLISHED" && (
        <>
          <SearchState product={product} />
          <ErrorWithReload error={retire.error} />
          <button className="button button-red" disabled={retire.isPending} onClick={askToRetire}>
            Stop selling
          </button>
        </>
      )}
      {product.status === "RETIRED" && <p>Customers can no longer find or buy it.</p>}
    </div>
  );
}

function SearchState({ product }) {
  const isInSearch = useIsInSearch(product);
  return <p role="status">{isInSearch ? "The search is up to date." : "Updating search..."}</p>;
}

function Result({ change, error }) {
  if (error || change.error) {
    return <ErrorWithReload error={error ?? change.error} />;
  }
  return change.isSuccess && <p role="status">Saved.</p>;
}

function ErrorWithReload({ error }) {
  return (
    <>
      <ErrorMessage error={error} />
      {error?.code === "STALE_VERSION" && (
        <p>
          <button type="button" className="link-button" onClick={() => window.location.reload()}>
            Load the product again
          </button>
        </p>
      )}
    </>
  );
}
