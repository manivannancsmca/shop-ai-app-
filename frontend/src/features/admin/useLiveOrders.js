import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { watchEvents } from "../../shared/httpClient.js";
import { atMostEvery } from "../live/atMostEvery.js";
import { connectThisTab } from "../live/liveConnection.js";

const SHOW_CHANGE = 4000; // milliseconds, as long as the animation "just-changed" in admin.css

const isAdminList = ({ queryKey }) => queryKey[0] === "admin" && queryKey[1] === "list";
/** The list on the page, and the order in the panel. */
const isOrder = (query) =>
  (isAdminList(query) && query.queryKey[2] === "orders") || (query.queryKey[0] === "admin" && query.queryKey[1] === "order");
/** The charts, and the numbers in the tabs and in the bell. */
const isNumber = (query) => isAdminList(query) && query.queryKey[2] !== "orders";

/**
 * Loads the orders again as soon as something happens to one of them, also if a customer or another admin did it.
 * @returns {number[]} the ids of the orders that changed in the last seconds, so the list can show where to look
 */
export function useLiveOrders() {
  const queryClient = useQueryClient();
  const [changedIds, setChangedIds] = useState([]);

  useEffect(() => {
    let newIds = [];
    let wasConnected = false;
    let marksTimer;

    function load(predicate) {
      // Nobody looks at this tab? Then it is enough to load when the admin comes back. React Query does that
      queryClient.invalidateQueries({ predicate, refetchType: document.hidden ? "none" : "active" });
    }

    // The gateway allows 120 calls per minute. The numbers are about 15 calls, so we load them less often
    const loadNumbers = atMostEvery(20_000, () => load(isNumber));
    const loadOrders = atMostEvery(3000, () => {
      load(isOrder);
      setChangedIds(newIds);
      newIds = [];
      clearTimeout(marksTimer);
      marksTimer = setTimeout(() => setChangedIds([]), SHOW_CHANGE);
    });

    function loadAll() {
      loadOrders();
      loadNumbers();
    }

    const disconnect = connectThisTab(
      (onEvent, signal) => watchEvents("/api/admin/live-orders", onEvent, signal),
      (name, data) => {
        if (name === "order") {
          newIds.push(data.orderId);
          loadAll();
        } else if (name === "ready") {
          // The first time, the page has just loaded everything. After a break, something can be missing
          if (wasConnected) loadAll();
          wasConnected = true;
        }
      },
    );
    // If the connection never works, the list is at most one minute old. The numbers do the same, see useWaitingWork
    const timer = setInterval(loadOrders, 60_000);
    return () => {
      disconnect();
      clearInterval(timer);
      clearTimeout(marksTimer);
    };
  }, [queryClient]);

  return changedIds;
}
