import { Link } from "react-router";

/**
 * Opens the page "Ask our team" with a prepared question. The customer can change it, and sends it with a click.
 * The texts are in "state" and not in the address, because addresses are saved in the history and in logs.
 * @param {{text?: string, kadaiAnswer?: string, children?: string}} props kadaiAnswer: the answer that did not help
 */
export function AskTeamLink({ text = "", kadaiAnswer = null, children = "Ask our team" }) {
  return (
    <Link to="/support" state={{ text, kadaiAnswer }}>
      {children}
    </Link>
  );
}
