import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { useAiSettings, useAiSettingsChange, useReloadAiSettings } from "./adminHooks.js";

const SWITCHES = {
  assistantOn: "Ask Kadai answers questions",
  ordersOn: "It can look at the orders of the customer",
  reviewsOn: "It can summarize reviews",
  buyingOn: "It can prepare an order",
};

const LIMITS = {
  tokensPerCustomer: { label: "Tokens per customer", min: 1000, max: 10000000, step: 1 },
  moneyPerDay: { label: "Money in ₹, in total", min: 1, max: 1000000, step: 0.01 },
};

const PRICES = {
  inputPrice: { label: "Reading, in ₹", min: 0, max: 1000000, step: 0.01 },
  outputPrice: { label: "Writing, in ₹", min: 0, max: 1000000, step: 0.01 },
};

export function AiSettings() {
  const { data, error } = useAiSettings();
  return (
    <section className="card ai-settings">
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
    for (const name of Object.keys({ ...LIMITS, ...PRICES })) {
      change[name] = Number(form.get(name));
    }
    save.mutate(change);
  }

  return (
    // After a new input, the text "Saved" is not true any more
    <form onSubmit={submit} onChange={() => save.reset()}>
      <div className="switches">
        {Object.entries(SWITCHES).map(([name, title]) => (
          <label key={name}>
            {title}
            <input type="checkbox" role="switch" name={name} defaultChecked={settings[name]} />
          </label>
        ))}
      </div>
      <NumberFields title="Limits for one day" fields={LIMITS} settings={settings} errors={save.error?.fieldErrors} />
      <NumberFields title="Price for 1 million tokens" fields={PRICES} settings={settings} errors={save.error?.fieldErrors} />
      <p className="quiet ai-note">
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

function NumberFields({ title, fields, settings, errors }) {
  return (
    <fieldset>
      <legend>{title}</legend>
      <div className="ai-fields">
        {Object.entries(fields).map(([name, { label, ...limits }]) => (
          <Field key={name} type="number" name={name} label={label} defaultValue={settings[name]} {...limits}
            error={errors?.[name]} />
        ))}
      </div>
    </fieldset>
  );
}
