/** publishedVersion is null if customers cannot read the document. */
export function documentStatus({ version, publishedVersion }) {
  if (publishedVersion === null) {
    return "Not published";
  }
  return publishedVersion === version ? "Published" : `Changed. Customers read version ${publishedVersion}`;
}
