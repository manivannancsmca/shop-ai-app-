import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";

export function ChangeName({ fullName }) {
  const queryClient = useQueryClient();
  const [isOpen, setIsOpen] = useState(false);
  const change = useMutation({
    mutationFn: (newName) => request("PUT", "/api/auth/account", { fullName: newName }),
    onSuccess: (account) => {
      queryClient.setQueryData(["account"], account);
      setIsOpen(false);
    },
  });

  function submit(event) {
    event.preventDefault();
    change.mutate(new FormData(event.target).get("fullName"));
  }

  if (!isOpen) {
    return (
      <p>
        Name: {fullName}{" "}
        <button className="link-button" onClick={() => setIsOpen(true)}>
          Change name
        </button>
      </p>
    );
  }
  return (
    <form className="small-form" onSubmit={submit}>
      <Field label="Full name" name="fullName" autoComplete="name" maxLength={100} defaultValue={fullName}
        error={change.error?.fieldErrors?.fullName} />
      <ErrorMessage error={change.error} />
      <Button disabled={change.isPending}>Save name</Button>
      <Button type="button" variant="white" onClick={() => setIsOpen(false)}>
        Cancel
      </Button>
    </form>
  );
}
