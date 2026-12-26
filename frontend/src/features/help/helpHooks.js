import { useQueries, useQuery } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";

/** The names of all help pages: [{id, title}] */
export function useHelpDocuments() {
  return useQuery({
    queryKey: ["help"],
    queryFn: () => request("GET", "/api/knowledge/documents"),
  });
}

/** One help page with its texts: {id, title, sections: [{title, text}]} */
export function useHelpDocument(id) {
  return useQuery(documentQuery(id));
}

/** The texts of all help pages, for the topics and the search. There are only a few pages, and they are short. */
export function useHelpTexts(documents) {
  const results = useQueries({ queries: documents.map(({ id }) => documentQuery(id)) });
  return {
    texts: results.map(({ data }) => data).filter(Boolean),
    isLoading: results.some(({ isPending }) => isPending),
    error: results.find(({ error }) => error)?.error,
  };
}

function documentQuery(id) {
  return {
    queryKey: ["help", String(id)], // the id from the address is a text
    queryFn: () => request("GET", `/api/knowledge/documents/${encodeURIComponent(id)}`),
  };
}
