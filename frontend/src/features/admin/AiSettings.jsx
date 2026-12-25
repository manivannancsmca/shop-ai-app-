import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { useAiSettings, useAiSettingsChange, useReloadAiSettings } from "./adminHooks.js";

const SWITCHES = {
  assistantOn: "Ask Kadai answers questions",
  ordersOn: "It can look at the orders of the customer",
  reviewsOn: "It can summarize reviews",
  buyingOn: "It can prepare an order",
};

const NUMBERS = {
  tokensPerCustomer: { label: "Tokens for each customer and day", min: 1000, max: 10000000, step: 1 },
  moneyPerDay: { label: "Money for one day in rupees, all customers together", min: 1, max: 1000000, step: 0.01 },
  inputPrice: { label: "Price for reading 1 million tokens, in rupees", min: 0, max: 1000000, step: 0.01 },
  outputPrice: { label: "Price for writing 1 million tokens, in rupees", min: 0, max: 1000000, step: 0.01 },
};

export function AiSettings() {
  const { data, error } = useAiSettings();
  return (
    <section>
      <h2>Settings</h2>
      <ErrorMessage error={error} />
      {data && <SettingsForm settings={data} />}
    </section>
  );
}

function SettingsForm({ settings }) {
  const save = useAiSettingsChange();
  const reload = useReloadAiSettings();

  function submit(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    const change = { version: settings.version };
    for (const name of Object.keys(SWITCHES)) {
      change[name] = form.has(name); // the browser does not send a checkbox that is off
    }
    for (const name of Object.keys(NUMBERS)) {
      change[name] = Number(form.get(name));
    }
    save.mutate(change);
  }

  return (
    // After a new input, the text "Saved" is not true any more
    <form className="admin-form" onSubmit={submit} onChange={() => save.reset()}>
      <div className="switches">
        {Object.entries(SWITCHES).map(([name, title]) => (
          <label key={name}>
            {title}
            <input type="checkbox" role="switch" name={name} defaultChecked={settings[name]} />
          </label>
        ))}
      </div>
      <div className="address-fields">
        {Object.entries(NUMBERS).map(([name, { label, ...limits }]) => (
          <Field key={name} type="number" name={name} label={label} defaultValue={settings[name]} {...limits}
            error={save.error?.fieldErrors?.[name]} />
        ))}
      </div>
      <p className="quiet">
        Our model runs on our own computer, so the prices are 0. With a paid model, copy the prices from its price list. A new
        price counts only for new answers.
      </p>
      <ErrorMessage error={save.error} />
      {save.error?.code === "STALE_VERSION" && (
        <p>
          <button type="button" className="link-button" onClick={reload}>
            Load the settings again
          </button>
        </p>
      )}
      {save.isSuccess && <p role="status">Saved. The assistant uses it in a few seconds.</p>}
      <button className="button" disabled={save.isPending}>
        Save settings
      </button>
    </form>
  );
}
