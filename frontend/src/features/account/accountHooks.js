import { useQuery } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";

/** The name and the email of the customer. */
export function useAccount() {
  return useQuery({
    queryKey: ["account"],
    queryFn: () => request("GET", "/api/auth/account"),
  });
}
