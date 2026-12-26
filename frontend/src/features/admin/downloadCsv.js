/** Saves a text as a file on the computer of the admin. Excel can open it. */
export function downloadCsv(fileName, text) {
  // \uFEFF tells Excel that the text is UTF-8
  const address = URL.createObjectURL(new Blob(["\uFEFF", text], { type: "text/csv" }));
  const link = document.createElement("a");
  link.href = address;
  link.download = fileName;
  link.click();
  URL.revokeObjectURL(address);
}
