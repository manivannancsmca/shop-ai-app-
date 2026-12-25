import { useSearchParams } from "react-router";

/**
 * The search, the tab and the page of a list are in the address, so the back button works.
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

  return {
    params,
    text: params.get("q") ?? "",
    status: params.get("status") ?? "",
    page: Number(params.get("page") ?? 0),
    size: Number(params.get("size") ?? 20),
    change,
    clear: () => setParams({}),
  };
}
