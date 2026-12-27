import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { DeleteButton } from "../../shop/DeleteButton.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { shrinkPhoto } from "./shrinkPhoto.js";

const MAX_PHOTOS = 4; // the same number as in ExtraPhotoService

/** Photos that only the product page shows, for example the back side. The list has only the ids. */
export function ExtraPhotosBox({ product }) {
  const path = `/api/admin/products/${product.id}/extra-photos`;
  const { data: photoIds, error } = useAdminList(path);
  return (
    <div className="panel-box">
      <h3>More photos</h3>
      <p className="quiet">Customers see them on the product page, after the main photo. At most {MAX_PHOTOS}.</p>
      <ErrorMessage error={error} />
      <ul className="extra-photos">
        {photoIds?.map((photoId, index) => (
          <ExtraPhoto key={photoId} photoIds={photoIds} index={index} path={path} />
        ))}
      </ul>
      {photoIds?.length < MAX_PHOTOS && <AddPhoto path={path} />}
    </div>
  );
}

function ExtraPhoto({ photoIds, index, path }) {
  const photoId = photoIds[index];
  const name = `photo ${index + 1}`;
  const remove = useAdminChange("DELETE", `${path}/${photoId}`);
  const changeOrder = useAdminChange("PUT", path);

  function moveForward() {
    const others = photoIds.filter((id) => id !== photoId);
    changeOrder.mutate({ photoIds: others.toSpliced(index - 1, 0, photoId) });
  }

  return (
    <li>
      <img src={`/api/product-photos/${photoId}`} alt={name} />
      <div>
        {index > 0 && (
          <button type="button" className="icon-button move-forward" aria-label={`Move ${name} forward`} title="Move forward"
            disabled={changeOrder.isPending} onClick={moveForward}>
            <Icon name="arrow" />
          </button>
        )}
        <DeleteButton label={`Remove ${name}`} disabled={remove.isPending} onClick={() => remove.mutate()} />
      </div>
      <ErrorMessage error={changeOrder.error ?? remove.error} />
    </li>
  );
}

function AddPhoto({ path }) {
  const [fileError, setFileError] = useState(null);
  const add = useAdminChange("POST", path);

  async function upload(event) {
    const input = event.target;
    try {
      const form = new FormData();
      form.append("file", await shrinkPhoto(input.files[0]), "photo.jpg");
      setFileError(null);
      add.mutate(form);
    } catch (error) {
      setFileError(error);
    }
    input.value = ""; // so the admin can choose the same file again
  }

  return (
    <>
      <Field label="Add a photo" type="file" accept="image/jpeg,image/png,image/webp" required={false}
        disabled={add.isPending} onChange={upload} />
      {add.isPending && <p role="status">Saving...</p>}
      <ErrorMessage error={fileError ?? add.error} />
    </>
  );
}
