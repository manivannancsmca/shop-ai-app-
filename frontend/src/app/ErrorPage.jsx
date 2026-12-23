/** Shown instead of a white page when our code has a bug. */
export function ErrorPage() {
  return (
    <main className="page">
      <h1>Something went wrong</h1>
      <p>Please load the page again.</p>
      <a href="/">Go to the start page</a>
    </main>
  );
}
