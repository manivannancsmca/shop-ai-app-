import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { useWishlist, useWishlistChange } from "./wishlistHooks.js";

export function WishlistButton({ productId }) {
  const { isSignedIn } = useAuth();
  const { data: wishlist } = useWishlist();
  const add = useWishlistChange("PUT");
  const remove = useWishlistChange("DELETE");

  if (!isSignedIn) {
    return (
      <Link className="wishlist-action" to="/sign-in"
        state={{ from: `/products/${productId}`, message: "Sign in to use your wishlist." }}>
        <Icon name="heart" /> Add to wishlist
      </Link>
    );
  }
  const isInWishlist = wishlist?.items.some((item) => item.productId === productId);
  const change = isInWishlist ? remove : add;
  return (
    <>
      <button className="link-button wishlist-action" disabled={!wishlist || change.isPending}
        onClick={() => change.mutate(productId)}>
        <Icon name="heart" /> {isInWishlist ? "Remove from wishlist" : "Add to wishlist"}
      </button>
      <ErrorMessage error={add.error ?? remove.error} />
    </>
  );
}
