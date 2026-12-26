import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { useAdminChange, useCategories, useCustomer } from "./adminHooks.js";
import { limitDay } from "./calendar.js";
import { today } from "./dashboard/period.js";
import { DateInput } from "./DateInput.jsx";
import { markSaved, markUnsaved, PanelHead } from "./SidePanel.jsx";

/**
 * The form in the side panel.
 * @param {{customerId: string | null, close: () => void, onCreated: (code: string) => void}} props
 *   customerId: only this customer can use the coupon. null: for all customers
 */
export function NewCoupon({ customerId, close, onCreated }) {
  const create = useAdminChange("POST", "/api/admin/coupons");
  const { data: categories, error: categoriesError } = useCategories();
  const fieldErrors = create.error?.fieldErrors ?? {};
  const [kind, setKind] = useState("percent");
  const [firstDay, setFirstDay] = useState(today);

  function submit(event) {
    event.preventDefault();
    const formElement = event.target;
    const form = new FormData(formElement);
    create.mutate(
      {
        code: form.get("code"),
        customerId,
        category: form.get("category"), // empty: for all products
        [kind]: Number(form.get(kind)), // the server accepts only one of the two
        minimumTotal: Number(form.get("minimumTotal")),
        maxUses: customerId ? 1 : Number(form.get("maxUses")),
        firstDay: form.get("firstDay"),
        lastDay: form.get("lastDay"),
      },
      {
        onSuccess: (coupon) => {
          onCreated(coupon.code);
          markSaved(formElement);
          close();
        },
      },
    );
  }

  return (
    <>
      <PanelHead title="New coupon" close={close}>
        {customerId && <OnlyFor customerId={customerId} />}
        <p className="quiet">You cannot change a coupon later. But you can stop it, and create a new one.</p>
      </PanelHead>
      <form className="panel-form" onSubmit={submit} onInput={markUnsaved}>
        <div className="panel-body">
          <div className="panel-box panel-fields coupon-fields">
            <Field label="Code, 4 to 20 letters and numbers" name="code" pattern="[A-Za-z0-9]{4,20}" maxLength={20}
              autoComplete="off" error={fieldErrors.code} data-focus />
            <Field label="Kind of discount" as="select" value={kind} onChange={(event) => setKind(event.target.value)}>
              <option value="percent">Percentage</option>
              <option value="amount">Fixed amount</option>
            </Field>
            {kind === "percent" ? (
              <Field key="percent" label="Discount in percent" name="percent" type="number" min={1} max={90}
                error={fieldErrors.percent} />
            ) : (
              <Field key="amount" label="Discount in rupees, less than the minimum order" name="amount" type="number" min={1}
                max={1000000} step={0.01} error={fieldErrors.amount} />
            )}
            <Field label="For which products?" as="select" name="category" required={false} error={fieldErrors.category}>
              <option value="">All products</option>
              {categories?.map((category) => (
                <option key={category.id}>{category.name}</option>
              ))}
            </Field>
            <Field label="Minimum order in rupees" name="minimumTotal" type="number" min={0} max={10000000} step={0.01}
              defaultValue={0} error={fieldErrors.minimumTotal} />
            {!customerId && ( // a customer can use each coupon only once
              <Field label="How many orders can use it?" name="maxUses" type="number" min={1} max={1000000}
                error={fieldErrors.maxUses} />
            )}
            <Field label="First day" name="firstDay" as={DateInput} min={today()} defaultValue={today()}
              onInput={(event) => setFirstDay(event.target.value)} error={fieldErrors.firstDay} />
            <Field label="Last day" name="lastDay" as={DateInput} min={limitDay(firstDay, today())}
              error={fieldErrors.lastDay} />
          </div>
        </div>
        <footer className="panel-foot">
          <ErrorMessage error={create.error ?? categoriesError} />
          <button type="button" className="button button-white" onClick={close}>
            Cancel
          </button>
          <button className="button" disabled={create.isPending}>
            Create coupon
          </button>
        </footer>
      </form>
    </>
  );
}

function OnlyFor({ customerId }) {
  const { data: customer, error } = useCustomer(customerId);
  if (error) {
    return <ErrorMessage error={error} />;
  }
  return <p>{`Only for ${customer?.fullName ?? "…"}, for one order. Tell the customer the code, we do not send it.`}</p>;
}
