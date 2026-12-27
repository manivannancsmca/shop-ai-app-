import { useIsFetching, useIsMutating } from "@tanstack/react-query";
import { useNavigation } from "react-router";

/**
 * A coloured line that runs along the top of the screen while the shop loads a page, loads data or saves something.
 * Every layout has one, so the pages do nothing for it. A screen reader hears the texts of the pages instead.
 */
export function LoadingBar() {
  const isPageLoading = useNavigation().state !== "idle"; // the file of the page
  const isDataLoading = useIsFetching({ predicate: isNew }) > 0;
  const isSaving = useIsMutating() > 0;
  const isBusy = isPageLoading || isDataLoading || isSaving;
  return <div className={isBusy ? "loading-bar busy" : "loading-bar"} aria-hidden="true" />;
}

/** Data that is not on the screen yet. Not: old data that is checked again, and the suggestions for every typed letter. */
function isNew({ state, queryKey }) {
  return state.status === "pending" && !queryKey.includes("suggestions");
}
