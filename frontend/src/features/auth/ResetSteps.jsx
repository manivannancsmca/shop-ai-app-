const STEPS = ["Your email", "Open the link", "New password"];

/** Shows how far the customer is with a new password. current is 1, 2 or 3. */
export function ResetSteps({ current }) {
  return (
    <ol className="reset-steps" aria-label="Steps to a new password">
      {STEPS.map((text, index) => {
        const number = index + 1;
        return (
          <li key={text} className={number < current ? "done" : ""} aria-current={number === current ? "step" : undefined}>
            {text}
          </li>
        );
      })}
    </ol>
  );
}
