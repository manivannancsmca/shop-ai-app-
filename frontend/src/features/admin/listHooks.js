import { useSearchParams } from "react-router";

/**
 * The search, the filters, the order and the page of a list are in the address, so the back button works.
 * "change" changes a part of the address. An empty value removes it. Without a new page number, the list starts again.
 */
export function useListAddress() {
  const [params, setParams] = useSearchParams();

  function change(changes, options) {
    setParams((old) => {
      const next = new URLSearchParams(old);
      next.delete("page");
      for (const [name, value] of Object.entries(changes)) {
        if (value) next.set(name, value);
        else next.delete(name);
      }
      return next;
    }, options);
  }

  // The days, the prices and the order. Only what is in the address, so the server gets nothing that the admin did not choose
  const options = {};
  for (const name of ["from", "to", "sort", "minPrice", "maxPrice"]) {
    if (params.get(name)) options[name] = params.get(name);
  }
  if (params.get("desc") === "true") options.desc = true;

  return {
    params,
    options,
    text: params.get("q") ?? "",
    status: params.get("status") ?? "",
    page: Number(params.get("page") ?? 0),
    size: Number(params.get("size") ?? 20),
    change,
    /** Removes the search, the filters and the order. The number of rows is no filter, so it stays. */
    clear: () => setParams(params.has("size") ? { size: params.get("size") } : {}),
  };
}
