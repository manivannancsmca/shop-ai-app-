import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { DeleteButton } from "../../shop/DeleteButton.jsx";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { ListSearch } from "./ListSearch.jsx";

/** "Goes well with": the products that customers see together with this one. */
export function MatchBox({ product }) {
  const path = `/api/admin/products/${product.id}/matches`;
  const { data: matches, error } = useAdminList(path);
  return (
    <div className="panel-box match-box">
      <h3>Goes well with</h3>
      <p className="quiet">Customers see these on the product page, and Ask Kadai recommends them. It counts for both products.</p>
      <ErrorMessage error={error} />
      {matches?.length === 0 && <p>No products yet.</p>}
      {matches?.map((match) => (
        <Match key={match.id} match={match} path={path} />
      ))}
      {matches && <AddMatch product={product} matches={matches} path={path} />}
    </div>
  );
}

function Match({ match, path }) {
  const remove = useAdminChange("DELETE", `${path}/${match.id}`);
  return (
    <>
      <div className="match-line">
        <span>
          {match.name}
          {match.status !== "PUBLISHED" && <span className="quiet"> (customers do not see it now)</span>}
        </span>
        <DeleteButton label={`Remove ${match.name}`} disabled={remove.isPending} onClick={() => remove.mutate()} />
      </div>
      <ErrorMessage error={remove.error} />
    </>
  );
}

/** The admin searches a product, and adds it with one click. */
function AddMatch({ product, matches, path }) {
  const [text, setText] = useState("");
  return (
    <div className="add-match">
      <ListSearch name="Products to add" placeholder="Search a product to add" text={text} onSearch={setText} />
      {text && <FoundProducts text={text} product={product} matches={matches} path={path} />}
    </div>
  );
}

function FoundProducts({ text, product, matches, path }) {
  // Only published products: customers cannot see the others
  const params = new URLSearchParams({ q: text, status: "PUBLISHED", size: 10 });
  const { data, error } = useAdminList("/api/admin/products", params);
  const found = data?.products.filter((other) => other.id !== product.id);

  return (
    <>
      <ErrorMessage error={error} />
      {found?.length === 0 && <p className="quiet">We found no other product.</p>}
      {data?.correctedText && <p className="quiet">This is what we found for {data.correctedText}.</p>}
      {found?.map((other) => (
        <FoundProduct key={other.id} other={other} path={path} isAdded={matches.some((match) => match.id === other.id)} />
      ))}
      {data?.total > data?.products.length && <p className="quiet">There are more. Write another word to find them.</p>}
    </>
  );
}

function FoundProduct({ other, path, isAdded }) {
  const add = useAdminChange("PUT", `${path}/${other.id}`);
  return (
    <>
      <div className="match-line">
        <span>{other.name}</span>
        {isAdded ? (
          <span className="quiet">Added</span>
        ) : (
          <button className="button button-white button-small" aria-label={`Add ${other.name}`} disabled={add.isPending} onClick={() => add.mutate()}>
            Add
          </button>
        )}
      </div>
      <ErrorMessage error={add.error} />
    </>
  );
}
