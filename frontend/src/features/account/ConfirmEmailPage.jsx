import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";

/** The link in the email to the new address opens this page. A button, because some mail programs open each link. */
export function ConfirmEmailPage() {
  const [params] = useSearchParams();
  const queryClient = useQueryClient();
  const confirm = useMutation({
    mutationFn: () => request("POST", "/api/auth/confirm-email", { token: params.get("token") ?? "" }),
    onSuccess: (account) => queryClient.setQueryData(["account"], account),
  });

  return (
    <>
      <title>New email | Kadai</title>
      <h1>Your new email address</h1>
      {confirm.isSuccess ? (
        <p role="status">Your email address is now {confirm.data.email}. Use it the next time you sign in.</p>
      ) : (
        <>
          <p>Click the button to use this address for your account.</p>
          <ErrorMessage error={confirm.error} />
          <Button onClick={() => confirm.mutate()} disabled={confirm.isPending}>
            Use the new address
          </Button>
        </>
      )}
      <p>
        <Link to="/account">Back to your account</Link>
      </p>
    </>
  );
}
