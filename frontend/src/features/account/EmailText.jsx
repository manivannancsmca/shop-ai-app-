/** An email address. In a narrow box the line breaks after the @, and not in the middle of a word. */
export function EmailText({ email }) {
  const end = email.lastIndexOf("@") + 1;
  return (
    <>
      {email.slice(0, end)}
      <wbr />
      {email.slice(end)}
    </>
  );
}
