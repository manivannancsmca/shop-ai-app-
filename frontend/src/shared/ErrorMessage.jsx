/** Shows an error. role="alert" makes a screen reader say it immediately. */
export function ErrorMessage({ error }) {
  if (!error) {
    return null;
  }
  return (
    <p className="error-message" role="alert">
      {error.message}
    </p>
  );
}
