import { useQuery } from "@tanstack/react-query";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { request } from "../../shared/httpClient.js";
import { ChangeEmail } from "./ChangeEmail.jsx";
import { ChangeName } from "./ChangeName.jsx";
import { ChangePassword } from "./ChangePassword.jsx";

/** The email, the name and the password of the customer. */
export function AccountDetails() {
  const { data: account, error } = useQuery({
    queryKey: ["account"],
    queryFn: () => request("GET", "/api/auth/account"),
  });

  return (
    <section className="card">
      <h2>Your details</h2>
      <ErrorMessage error={error} />
      {account && (
        <>
          <ChangeEmail email={account.email} />
          <ChangeName fullName={account.fullName} />
        </>
      )}
      <ChangePassword />
    </section>
  );
}
