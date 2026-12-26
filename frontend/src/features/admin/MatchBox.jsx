import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { DeleteButton } from "../../shop/DeleteButton.jsx";
import { useAdminChange, useAdminList } from "./adminHooks.js";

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

function AddMatch({ product, matches, path }) {
  const [otherId, setOtherId] = useState("");
  // The newest 100. A bigger shop needs a search field here
  const { data } = useAdminList("/api/admin/products", new URLSearchParams({ status: "PUBLISHED", size: 100 }));
  const add = useAdminChange("PUT", `${path}/${otherId}`, () => setOtherId(""));

  const others = (data?.products ?? [])
    .filter((other) => other.id !== product.id && !matches.some((match) => match.id === other.id))
    .toSorted((a, b) => a.name.localeCompare(b.name));

  function submit(event) {
    event.preventDefault();
    add.mutate();
  }

  return (
    <form onSubmit={submit}>
      <Field as="select" label="Add a product" value={otherId} onChange={(event) => setOtherId(event.target.value)}>
        <option value="">Choose a product</option>
        {others.map((other) => (
          <option key={other.id} value={other.id}>
            {other.name}
          </option>
        ))}
      </Field>
      <ErrorMessage error={add.error} />
      <button className="button" disabled={!otherId || add.isPending}>
        Add
      </button>
    </form>
  );
}
