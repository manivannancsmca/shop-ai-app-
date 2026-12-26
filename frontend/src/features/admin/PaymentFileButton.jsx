import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { today } from "./dashboard/period.js";
import { downloadCsv } from "./downloadCsv.js";
import { formatMonth, listMonths, toPaymentCsv } from "./paymentFile.js";

/** A button that opens a small window. There the admin chooses a month and gets a file for the bookkeeping. */
export function PaymentFileButton() {
  const months = listMonths(today(), 24);
  const [month, setMonth] = useState(months[0]);
  const file = useMutation({
    mutationFn: () => request("GET", `/api/admin/payments/paid?month=${month}`),
    onSuccess: (payments) => {
      if (payments.length > 0) {
        downloadCsv(`payments-${month}.csv`, toPaymentCsv(payments));
      }
    },
  });

  function choose(event) {
    setMonth(event.target.value);
    file.reset(); // the message is about the old month
  }

  return (
    <>
      <Button type="button" variant="white" size="small" icon="download" popoverTarget="payment-file">
        Download for Excel
      </Button>
      <div id="payment-file" className="bar-menu" popover="auto">
        <h2>Paid orders of one month</h2>
        <p className="quiet">
          Also the orders that were refunded later. The day is the day when the customer opened the payment page.
        </p>
        <div className="field">
          <label htmlFor="payment-month">Month</label>
          <select id="payment-month" value={month} disabled={file.isPending} onChange={choose}>
            {months.map((name) => (
              <option key={name} value={name}>
                {formatMonth(name)}
              </option>
            ))}
          </select>
        </div>
        <Button type="button" disabled={file.isPending} onClick={() => file.mutate()}>
          {file.isPending ? "Loading…" : "Download"}
        </Button>
        <ErrorMessage error={file.error} />
        <p role="status">{file.data && describe(file.data.length, month)}</p>
      </div>
    </>
  );
}

function describe(count, month) {
  if (count === 0) return `There are no paid orders in ${formatMonth(month)}.`;
  return `The file has ${count} ${count === 1 ? "order" : "orders"}.`;
}
