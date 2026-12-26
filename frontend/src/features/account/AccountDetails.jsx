import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { useAccount } from "./accountHooks.js";
import { ChangeEmail } from "./ChangeEmail.jsx";
import { ChangeName } from "./ChangeName.jsx";
import { ChangePassword } from "./ChangePassword.jsx";

/** The name, the email and the password of the customer. */
export function AccountDetails() {
  const { data: account, error } = useAccount();

  return (
    <section className="card">
      <h2>Your details</h2>
      <ErrorMessage error={error} />
      <ul className="detail-list">
        {account && (
          <>
            <ChangeName fullName={account.fullName} />
            <ChangeEmail email={account.email} />
          </>
        )}
        <ChangePassword />
      </ul>
    </section>
  );
}
