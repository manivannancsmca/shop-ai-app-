# How each API works

One page for each API: who calls it, what it needs, a flow diagram, the answer and the errors.
There are 201 APIs in 13 services.

**Read these two pages first:**

1. [What happens with every request](every-request.md): login check, limits and errors. This is the same for all APIs.
2. [Events](events.md): what other services do after the answer.

**Good examples to start with:**

| Story | Read in this order |
|---|---|
| A customer buys something | [Add to the cart](cart-service/put-cart-items-productid.md), [get an offer](order-service/post-quotes.md), [place the order](order-service/post-orders.md), [pay](payment-service/post-payments-orders-orderid-start.md) |
| A customer sends something back | [Ask for a return](order-service/post-orders-orderid-returns.md), [accept it](order-service/post-admin-returns-id-accept.md), [the product arrives](order-service/post-admin-returns-id-receive.md) |
| An admin changes a price | [Change the price](product-command-service/put-admin-products-id-price.md), [search products](product-query-service/get-search-products.md) |
| A login | [Log in](identity-service/post-auth-login.md), [get a new token](identity-service/post-auth-refresh.md), [log out](identity-service/post-auth-logout.md) |
| A question to the AI | [Ask Kadai](ai-assistant-service/post-ai-chats-chatid-messages-stream.md) |

GitHub and VS Code draw the diagrams. In VS Code, open a page and press `Ctrl+Shift+V`.
To try an API, use Swagger, see "Test the APIs in the browser" in the [README](../../README.md).

## The services

| Service | Port | Job | APIs |
|---|---|---|---|
| [order-service](#order-service) | 8105 | Offers, orders, returns, coupons, delivery times and reports | 45 |
| [payment-service](#payment-service) | 8106 | Payments and refunds | 16 |
| [cart-service](#cart-service) | 8103 | Cart and wishlist | 7 |
| [product-query-service](#product-query-service) | 8102 | Search and product details for customers | 4 |
| [product-command-service](#product-command-service) | 8101 | Products for admins, photos, reviews | 38 |
| [inventory-service](#inventory-service) | 8104 | Stock | 8 |
| [identity-service](#identity-service) | 9000 | Login, account, customers and tokens | 24 |
| [notification-service](#notification-service) | 8107 | Messages, emails, questions of customers, alerts and failed messages | 21 |
| [ai-assistant-service](#ai-assistant-service) | 8201 | Ask Kadai, the AI chat | 6 |
| [rag-service](#rag-service) | 8203 | Help documents and the search in them | 9 |
| [ai-governance-service](#ai-governance-service) | 8204 | Cost, limits and safety of the AI | 16 |
| [commerce-mcp-server](#commerce-mcp-server) | 8202 | Tools for AI applications | 6 |
| [api-gateway](#api-gateway) | 8088 | The front door. It has only one API of its own | 1 |

## order-service

**For customers and guests**

| API | What it does |
|---|---|
| [`POST /api/coupons/{code}/preview`](order-service/post-coupons-code-preview.md) | Try a coupon in the cart |
| [`GET /api/orders/returns`](order-service/get-orders-returns.md) | Show my last returns from all orders |
| [`GET /api/delivery-slots`](order-service/get-delivery-slots.md) | Show the delivery times for a PIN code |
| [`POST /api/orders`](order-service/post-orders.md) | Place an order |
| [`GET /api/orders/{id}`](order-service/get-orders-id.md) | Show one order |
| [`GET /api/orders`](order-service/get-orders.md) | List my orders |
| [`POST /api/orders/{id}/cancellation`](order-service/post-orders-id-cancellation.md) | Cancel my order |
| [`POST /api/quotes`](order-service/post-quotes.md) | Get an offer with the real price |
| [`GET /api/quotes/{id}`](order-service/get-quotes-id.md) | Show an offer |
| [`GET /api/orders/{orderId}/returns`](order-service/get-orders-orderid-returns.md) | Show the returns of my order |
| [`POST /api/orders/{orderId}/returns`](order-service/post-orders-orderid-returns.md) | Ask to return a product |
| [`PUT /api/orders/{orderId}/returns/{returnId}/parcel`](order-service/put-orders-orderid-returns-returnid-parcel.md) | Save the tracking number of a returned parcel |
| [`DELETE /api/orders/{orderId}/returns/{returnId}`](order-service/delete-orders-orderid-returns-returnid.md) | Cancel my return |
| [`POST /api/visits`](order-service/post-visits.md) | Count a visit |

**For admins**

| API | What it does |
|---|---|
| [`GET /api/admin/coupons`](order-service/get-admin-coupons.md) | List the coupons |
| [`POST /api/admin/coupons`](order-service/post-admin-coupons.md) | Create a coupon |
| [`POST /api/admin/coupons/{id}/stop`](order-service/post-admin-coupons-id-stop.md) | Stop a coupon |
| [`POST /api/admin/coupons/{id}/start`](order-service/post-admin-coupons-id-start.md) | Start a coupon again |
| [`GET /api/admin/delivery-times`](order-service/get-admin-delivery-times.md) | List the delivery times |
| [`POST /api/admin/delivery-times`](order-service/post-admin-delivery-times.md) | Create a delivery time |
| [`PUT /api/admin/delivery-times/{id}`](order-service/put-admin-delivery-times-id.md) | Change the number of orders of a delivery time |
| [`POST /api/admin/delivery-times/{id}/stop`](order-service/post-admin-delivery-times-id-stop.md) | Stop a delivery time |
| [`POST /api/admin/delivery-times/{id}/start`](order-service/post-admin-delivery-times-id-start.md) | Start a delivery time again |
| [`GET /api/admin/delivery-times/booked`](order-service/get-admin-delivery-times-booked.md) | Show how many orders we have to bring |
| [`GET /api/admin/delivery-times/closed-days`](order-service/get-admin-delivery-times-closed-days.md) | List the days without delivery |
| [`PUT /api/admin/delivery-times/closed-days/{day}`](order-service/put-admin-delivery-times-closed-days-day.md) | Close a day for deliveries |
| [`DELETE /api/admin/delivery-times/closed-days/{day}`](order-service/delete-admin-delivery-times-closed-days-day.md) | Deliver again on a closed day |
| [`GET /api/admin/orders`](order-service/get-admin-orders.md) | List all orders for the admin |
| [`POST /api/admin/orders/search`](order-service/post-admin-orders-search.md) | Search in all orders |
| [`GET /api/admin/orders/stuck`](order-service/get-admin-orders-stuck.md) | List the orders that are stuck |
| [`GET /api/admin/orders/deliveries`](order-service/get-admin-orders-deliveries.md) | List the orders of one delivery time |
| [`GET /api/admin/orders/{id}`](order-service/get-admin-orders-id.md) | Show one order to the admin |
| [`GET /api/admin/orders/{id}/saga`](order-service/get-admin-orders-id-saga.md) | Show what the services did for an order |
| [`POST /api/admin/orders/{id}/packing`](order-service/post-admin-orders-id-packing.md) | Mark an order as packed |
| [`POST /api/admin/orders/{id}/shipment`](order-service/post-admin-orders-id-shipment.md) | Mark an order as shipped |
| [`POST /api/admin/orders/{id}/delivery`](order-service/post-admin-orders-id-delivery.md) | Mark an order as delivered |
| [`POST /api/admin/orders/{id}/cancellation`](order-service/post-admin-orders-id-cancellation.md) | Cancel an order as the admin |
| [`GET /api/admin/reports/sales`](order-service/get-admin-reports-sales.md) | Show the sales of some days |
| [`GET /api/admin/reports/returns`](order-service/get-admin-reports-returns.md) | Show which products came back |
| [`GET /api/admin/returns`](order-service/get-admin-returns.md) | List all returns for the admin |
| [`POST /api/admin/returns/{id}/accept`](order-service/post-admin-returns-id-accept.md) | Accept a return |
| [`POST /api/admin/returns/{id}/refuse`](order-service/post-admin-returns-id-refuse.md) | Refuse a return |
| [`POST /api/admin/returns/{id}/receive`](order-service/post-admin-returns-id-receive.md) | Mark a returned product as arrived |

**Between services**

| API | What it does |
|---|---|
| [`GET /internal/customers/{id}/unfinished-orders`](order-service/get-internal-customers-id-unfinished-orders.md) | Count the open orders of a customer |
| [`GET /internal/orders/stuck`](order-service/get-internal-orders-stuck.md) | Count the stuck orders |

## payment-service

**For customers and guests**

| API | What it does |
|---|---|
| [`GET /api/payments/orders/{orderId}`](payment-service/get-payments-orders-orderid.md) | See the payment of an order |
| [`POST /api/payments/orders/{orderId}/start`](payment-service/post-payments-orders-orderid-start.md) | Start to pay for an order |
| [`POST /api/payments/orders/{orderId}/check`](payment-service/post-payments-orders-orderid-check.md) | Ask if an order is paid now |
| [`POST /api/payments/webhooks/sandbox`](payment-service/post-payments-webhooks-sandbox.md) | Receive a result from the pretend payment company |
| [`POST /api/payments/webhooks/razorpay`](payment-service/post-payments-webhooks-razorpay.md) | Receive a message from Razorpay |

**For admins**

| API | What it does |
|---|---|
| [`GET /api/admin/payments`](payment-service/get-admin-payments.md) | List the payments of all customers |
| [`GET /api/admin/payments/sums`](payment-service/get-admin-payments-sums.md) | Add up the payments of all customers |
| [`GET /api/admin/payments/paid`](payment-service/get-admin-payments-paid.md) | Get all paid orders of one month |
| [`POST /api/admin/payments/search`](payment-service/post-admin-payments-search.md) | Search the payments |
| [`POST /api/admin/payments/search/sums`](payment-service/post-admin-payments-search-sums.md) | Add up the payments of a search |
| [`POST /api/admin/payments/search/rebuild`](payment-service/post-admin-payments-search-rebuild.md) | Copy all payments to the search again |

**Between services**

| API | What it does |
|---|---|
| [`POST /sandbox/payments`](payment-service/post-sandbox-payments.md) | Pretend company: prepare a payment |
| [`GET /sandbox/payments/{reference}`](payment-service/get-sandbox-payments-reference.md) | Pretend company: see a payment |
| [`POST /sandbox/payments/{reference}/refund`](payment-service/post-sandbox-payments-reference-refund.md) | Pretend company: send the whole amount back |
| [`POST /sandbox/payments/{reference}/partial-refunds`](payment-service/post-sandbox-payments-reference-partial-refunds.md) | Pretend company: send a part of the money back |
| [`POST /sandbox/payments/{reference}/result`](payment-service/post-sandbox-payments-reference-result.md) | Pretend company: the customer pays, or the payment fails |

## cart-service

| API | What it does |
|---|---|
| [`GET /api/cart`](cart-service/get-cart.md) | Show the cart |
| [`PUT /api/cart/items/{productId}`](cart-service/put-cart-items-productid.md) | Add a product to the cart, or change its quantity |
| [`DELETE /api/cart/items/{productId}`](cart-service/delete-cart-items-productid.md) | Remove a product from the cart |
| [`POST /api/cart/merge`](cart-service/post-cart-merge.md) | Move the guest cart to the customer |
| [`GET /api/wishlist`](cart-service/get-wishlist.md) | Show the wishlist |
| [`PUT /api/wishlist/items/{productId}`](cart-service/put-wishlist-items-productid.md) | Add a product to the wishlist |
| [`DELETE /api/wishlist/items/{productId}`](cart-service/delete-wishlist-items-productid.md) | Remove a product from the wishlist |

## product-query-service

| API | What it does |
|---|---|
| [`GET /api/products/{id}`](product-query-service/get-products-id.md) | See one product |
| [`GET /api/search/brands`](product-query-service/get-search-brands.md) | Get the brands for the filter |
| [`GET /api/search/products`](product-query-service/get-search-products.md) | Search products |
| [`GET /api/search/suggestions`](product-query-service/get-search-suggestions.md) | Get suggestions for the search box |

## product-command-service

**For customers and guests**

| API | What it does |
|---|---|
| [`GET /api/categories`](product-command-service/get-categories.md) | List the categories for customers |
| [`GET /api/product-photos/extra`](product-command-service/get-product-photos-extra.md) | List the extra photos of a product for customers |
| [`GET /api/product-matches`](product-command-service/get-product-matches.md) | List products that go well with a product |
| [`GET /api/product-photos`](product-command-service/get-product-photos.md) | Find the photos that some products have now |
| [`GET /api/product-photos/{photoId}`](product-command-service/get-product-photos-photoid.md) | Load a photo |
| [`GET /api/reviews`](product-command-service/get-reviews.md) | List the reviews of a product |
| [`GET /api/reviews/ratings`](product-command-service/get-reviews-ratings.md) | Get the stars for some products |
| [`GET /api/reviews/all-ratings`](product-command-service/get-reviews-all-ratings.md) | Get the stars of all products |
| [`GET /api/reviews/rated-products`](product-command-service/get-reviews-rated-products.md) | Find the products with at least some stars |
| [`GET /api/reviews/mine`](product-command-service/get-reviews-mine.md) | Show my own review of a product |
| [`PUT /api/reviews/mine`](product-command-service/put-reviews-mine.md) | Write or change my review |
| [`DELETE /api/reviews/mine`](product-command-service/delete-reviews-mine.md) | Delete my review |

**For admins**

| API | What it does |
|---|---|
| [`GET /api/admin/reviews`](product-command-service/get-admin-reviews.md) | List and search the reviews for the admin |
| [`POST /api/admin/reviews/{id}/hide`](product-command-service/post-admin-reviews-id-hide.md) | Hide a review |
| [`POST /api/admin/reviews/{id}/show`](product-command-service/post-admin-reviews-id-show.md) | Show a hidden review again |
| [`GET /api/admin/categories`](product-command-service/get-admin-categories.md) | List all categories for the admin |
| [`POST /api/admin/categories`](product-command-service/post-admin-categories.md) | Add a new category |
| [`PUT /api/admin/categories/{id}`](product-command-service/put-admin-categories-id.md) | Change the name of a category |
| [`GET /api/admin/products/{id}/extra-photos`](product-command-service/get-admin-products-id-extra-photos.md) | List the extra photos of a product for the admin |
| [`POST /api/admin/products/{id}/extra-photos`](product-command-service/post-admin-products-id-extra-photos.md) | Add an extra photo to a product |
| [`PUT /api/admin/products/{id}/extra-photos`](product-command-service/put-admin-products-id-extra-photos.md) | Change the order of the extra photos |
| [`DELETE /api/admin/products/{id}/extra-photos/{photoId}`](product-command-service/delete-admin-products-id-extra-photos-photoid.md) | Remove an extra photo |
| [`POST /api/admin/products`](product-command-service/post-admin-products.md) | Add a new product |
| [`PUT /api/admin/products/{id}`](product-command-service/put-admin-products-id.md) | Change the details of a product |
| [`PUT /api/admin/products/{id}/price`](product-command-service/put-admin-products-id-price.md) | Change the price of a product |
| [`PUT /api/admin/products/{id}/photo`](product-command-service/put-admin-products-id-photo.md) | Set or replace the main photo of a product |
| [`DELETE /api/admin/products/{id}/photo`](product-command-service/delete-admin-products-id-photo.md) | Remove the main photo of a product |
| [`POST /api/admin/products/{id}/publish`](product-command-service/post-admin-products-id-publish.md) | Publish a product |
| [`POST /api/admin/products/{id}/retire`](product-command-service/post-admin-products-id-retire.md) | Stop selling a product |
| [`GET /api/admin/products/{id}`](product-command-service/get-admin-products-id.md) | Show one product to the admin |
| [`GET /api/admin/products`](product-command-service/get-admin-products.md) | List and search the products for the admin |
| [`GET /api/admin/products/{id}/matches`](product-command-service/get-admin-products-id-matches.md) | List the matches of a product for the admin |
| [`PUT /api/admin/products/{id}/matches/{otherId}`](product-command-service/put-admin-products-id-matches-otherid.md) | Connect two products that go well together |
| [`DELETE /api/admin/products/{id}/matches/{otherId}`](product-command-service/delete-admin-products-id-matches-otherid.md) | Disconnect two products |

**Between services**

| API | What it does |
|---|---|
| [`GET /internal/products`](product-command-service/get-internal-products.md) | Give the newest price to another service |
| [`GET /internal/categories`](product-command-service/get-internal-categories.md) | Give the names of all categories to another service |
| [`GET /api/published-products`](product-command-service/get-published-products.md) | List published products when Elasticsearch is down |
| [`GET /api/published-products/{id}`](product-command-service/get-published-products-id.md) | Show one published product when Elasticsearch is down |

## inventory-service

**For customers and guests**

| API | What it does |
|---|---|
| [`GET /api/stock`](inventory-service/get-stock.md) | Show customers how many pieces are left |

**For admins**

| API | What it does |
|---|---|
| [`GET /api/admin/stock`](inventory-service/get-admin-stock.md) | List the stock for the admin |
| [`GET /api/admin/stock/products`](inventory-service/get-admin-stock-products.md) | Show the stock of some products to the admin |
| [`POST /api/admin/stock/{productId}/adjustments`](inventory-service/post-admin-stock-productid-adjustments.md) | Add or remove pieces of a product |
| [`GET /api/admin/stock/movements`](inventory-service/get-admin-stock-movements.md) | Show the last changes of the stock |
| [`GET /api/admin/stock/{productId}/reservations`](inventory-service/get-admin-stock-productid-reservations.md) | Show which orders reserve a product |

**Between services**

| API | What it does |
|---|---|
| [`GET /api/stock/available-products`](inventory-service/get-stock-available-products.md) | List all products that are in stock |
| [`GET /internal/stock`](inventory-service/get-internal-stock.md) | Tell order-service how many pieces are free |

## identity-service

**For customers and guests**

| API | What it does |
|---|---|
| [`POST /api/auth/register`](identity-service/post-auth-register.md) | Create an account |
| [`POST /api/auth/login`](identity-service/post-auth-login.md) | Log in |
| [`POST /api/auth/refresh`](identity-service/post-auth-refresh.md) | Get a new access token |
| [`POST /api/auth/logout`](identity-service/post-auth-logout.md) | Log out |
| [`GET /api/auth/account`](identity-service/get-auth-account.md) | See my account |
| [`PUT /api/auth/account`](identity-service/put-auth-account.md) | Change my name |
| [`POST /api/auth/change-password`](identity-service/post-auth-change-password.md) | Change my password |
| [`POST /api/auth/delete-account`](identity-service/post-auth-delete-account.md) | Delete my account |
| [`POST /api/auth/change-email`](identity-service/post-auth-change-email.md) | Ask for a new email address |
| [`POST /api/auth/confirm-email`](identity-service/post-auth-confirm-email.md) | Use the link for a new email address |
| [`POST /api/auth/forgot-password`](identity-service/post-auth-forgot-password.md) | Ask for a link to choose a new password |
| [`POST /api/auth/reset-password`](identity-service/post-auth-reset-password.md) | Choose a new password with the link |

**For admins**

| API | What it does |
|---|---|
| [`POST /api/admin/customers/search`](identity-service/post-admin-customers-search.md) | Find customers |
| [`GET /api/admin/customers/{id}`](identity-service/get-admin-customers-id.md) | See one customer |
| [`POST /api/admin/customers/{id}/block`](identity-service/post-admin-customers-id-block.md) | Block a customer |
| [`POST /api/admin/customers/{id}/unblock`](identity-service/post-admin-customers-id-unblock.md) | Unblock a customer |
| [`GET /api/admin/token-keys`](identity-service/get-admin-token-keys.md) | See the keys for our tokens |
| [`POST /api/admin/token-keys`](identity-service/post-admin-token-keys.md) | Make a new key for our tokens |

**Between services**

| API | What it does |
|---|---|
| [`GET /internal/users/{id}`](identity-service/get-internal-users-id.md) | Get the email and name of one user |
| [`POST /internal/users/list`](identity-service/post-internal-users-list.md) | Get the emails and names of many users |
| [`GET /internal/admins`](identity-service/get-internal-admins.md) | Get the ids of all admins |
| [`GET /.well-known/jwks.json`](identity-service/get-well-known-jwks-json.md) | Get our public keys |
| [`POST /internal/service-token`](identity-service/post-internal-service-token.md) | Get a token for a service |
| [`POST /internal/token-exchange`](identity-service/post-internal-token-exchange.md) | Change a customer token into one for another service |

## notification-service

**For customers and guests**

| API | What it does |
|---|---|
| [`GET /api/notifications`](notification-service/get-notifications.md) | List the messages of a customer |
| [`GET /api/notifications/stream`](notification-service/get-notifications-stream.md) | Get new messages at once (live stream) |
| [`POST /api/notifications/{id}/read`](notification-service/post-notifications-id-read.md) | Mark a message as read |
| [`POST /api/support-requests`](notification-service/post-support-requests.md) | Ask our team a question |
| [`POST /api/support-requests/{id}/follow-ups`](notification-service/post-support-requests-id-follow-ups.md) | Write back after an answer of our team |
| [`GET /api/support-requests`](notification-service/get-support-requests.md) | List the own questions |

**For admins**

| API | What it does |
|---|---|
| [`GET /api/admin/alerts`](notification-service/get-admin-alerts.md) | List the problems that the shop found |
| [`GET /api/admin/alerts/backup`](notification-service/get-admin-alerts-backup.md) | See when the newest backup was made |
| [`GET /api/admin/failed-messages`](notification-service/get-admin-failed-messages.md) | List the messages that a service could not handle |
| [`POST /api/admin/failed-messages/retry`](notification-service/post-admin-failed-messages-retry.md) | Send many failed messages again |
| [`POST /api/admin/failed-messages/ignore`](notification-service/post-admin-failed-messages-ignore.md) | Ignore many failed messages |
| [`POST /api/admin/failed-messages/{id}/retry`](notification-service/post-admin-failed-messages-id-retry.md) | Send one failed message again |
| [`POST /api/admin/failed-messages/{id}/ignore`](notification-service/post-admin-failed-messages-id-ignore.md) | Ignore one failed message |
| [`GET /api/admin/live-orders`](notification-service/get-admin-live-orders.md) | See changed orders at once (live stream for admins) |
| [`GET /api/admin/support-requests`](notification-service/get-admin-support-requests.md) | List the questions of all customers |
| [`POST /api/admin/support-requests/search`](notification-service/post-admin-support-requests-search.md) | Search the questions of all customers |
| [`GET /api/admin/support-requests/{id}/conversation`](notification-service/get-admin-support-requests-id-conversation.md) | Read a whole conversation with a customer |
| [`POST /api/admin/support-requests/{id}/answer`](notification-service/post-admin-support-requests-id-answer.md) | Answer a question of a customer |

**Between services**

| API | What it does |
|---|---|
| [`POST /internal/password-reset-emails`](notification-service/post-internal-password-reset-emails.md) | Send the email with the link for a new password |
| [`POST /internal/account-deleted-emails`](notification-service/post-internal-account-deleted-emails.md) | Send the last email after an account is deleted |
| [`POST /internal/email-change-emails`](notification-service/post-internal-email-change-emails.md) | Send the link that confirms a new email address |

## ai-assistant-service

**For customers and guests**

| API | What it does |
|---|---|
| [`POST /api/ai/chats/{chatId}/messages`](ai-assistant-service/post-ai-chats-chatid-messages.md) | Ask Kadai a question, and get the complete answer at once |
| [`POST /api/ai/chats/{chatId}/messages`](ai-assistant-service/post-ai-chats-chatid-messages-stream.md) | Ask Kadai a question, and see the answer while it is written |
| [`POST /api/ai/chats/{chatId}/answers/{answerId}/rating`](ai-assistant-service/post-ai-chats-chatid-answers-answerid-rating.md) | Say if an answer of Ask Kadai was helpful |
| [`DELETE /api/ai/chats/{chatId}`](ai-assistant-service/delete-ai-chats-chatid.md) | Delete a chat with Ask Kadai |
| [`GET /api/ai/usage/me`](ai-assistant-service/get-ai-usage-me.md) | See how much of today's questions is used |

**For admins**

| API | What it does |
|---|---|
| [`POST /api/admin/assistant/questions`](ai-assistant-service/post-admin-assistant-questions.md) | Understand a question of an admin |

## rag-service

**For customers and guests**

| API | What it does |
|---|---|
| [`GET /api/knowledge/documents`](rag-service/get-knowledge-documents.md) | List the help pages |
| [`GET /api/knowledge/documents/{id}`](rag-service/get-knowledge-documents-id.md) | Read one help page |
| [`GET /api/knowledge/search`](rag-service/get-knowledge-search.md) | Find the parts of the help documents that can answer a question |

**For admins**

| API | What it does |
|---|---|
| [`GET /api/admin/knowledge/documents`](rag-service/get-admin-knowledge-documents.md) | List all help documents for the admin |
| [`GET /api/admin/knowledge/documents/{id}`](rag-service/get-admin-knowledge-documents-id.md) | Open one help document to edit it |
| [`POST /api/admin/knowledge/documents`](rag-service/post-admin-knowledge-documents.md) | Add a help document |
| [`PUT /api/admin/knowledge/documents/{id}`](rag-service/put-admin-knowledge-documents-id.md) | Change the text of a help document |
| [`POST /api/admin/knowledge/documents/{id}/publish`](rag-service/post-admin-knowledge-documents-id-publish.md) | Publish a help document |
| [`POST /api/admin/knowledge/documents/{id}/unpublish`](rag-service/post-admin-knowledge-documents-id-unpublish.md) | Hide a help document from customers |

## ai-governance-service

**For admins**

| API | What it does |
|---|---|
| [`GET /api/admin/ai/usage`](ai-governance-service/get-admin-ai-usage.md) | See how much the AI is used, and what it costs |
| [`GET /api/admin/ai/settings`](ai-governance-service/get-admin-ai-settings.md) | Read the settings of the AI |
| [`PUT /api/admin/ai/settings`](ai-governance-service/put-admin-ai-settings.md) | Change the settings of the AI |
| [`GET /api/admin/ai/picked-answers`](ai-governance-service/get-admin-ai-picked-answers.md) | List the answers that were picked by chance |
| [`PUT /api/admin/ai/picked-answers/{id}/decision`](ai-governance-service/put-admin-ai-picked-answers-id-decision.md) | Say if a picked answer is good or bad |
| [`GET /api/admin/ai/safety`](ai-governance-service/get-admin-ai-safety.md) | See how often our checks stopped the AI |
| [`GET /api/admin/ai/blocks`](ai-governance-service/get-admin-ai-blocks.md) | List what our checks stopped |
| [`GET /api/admin/ai/flagged-answers`](ai-governance-service/get-admin-ai-flagged-answers.md) | List the answers that customers did not like |
| [`POST /api/admin/ai/flagged-answers/{id}/check`](ai-governance-service/post-admin-ai-flagged-answers-id-check.md) | Mark a flagged answer as checked |
| [`POST /api/admin/ai/test-runs`](ai-governance-service/post-admin-ai-test-runs.md) | Save the result of a quality test |
| [`GET /api/admin/ai/test-runs`](ai-governance-service/get-admin-ai-test-runs.md) | List the last quality tests |
| [`GET /api/admin/ai/test-runs/{id}`](ai-governance-service/get-admin-ai-test-runs-id.md) | See one quality test with all questions |
| [`GET /api/admin/ai/tool-calls`](ai-governance-service/get-admin-ai-tool-calls.md) | List what the AI did in our shop |

**Between services**

| API | What it does |
|---|---|
| [`GET /internal/ai/money`](ai-governance-service/get-internal-ai-money.md) | How much of today's AI money is used? |
| [`GET /internal/ai/quality`](ai-governance-service/get-internal-ai-quality.md) | Did the last quality test find weak areas? |
| [`GET /internal/ai/settings`](ai-governance-service/get-internal-ai-settings.md) | What may the assistant do now? |

## commerce-mcp-server

| Tool | What it does |
|---|---|
| [`get_my_orders`](commerce-mcp-server/post-mcp-get-my-orders.md) | Let the AI read the orders of the customer |
| [`get_my_returns`](commerce-mcp-server/post-mcp-get-my-returns.md) | Let the AI read the returns of the customer |
| [`prepare_order`](commerce-mcp-server/post-mcp-prepare-order.md) | Let the AI prepare an order |
| [`find_products`](commerce-mcp-server/post-mcp-find-products.md) | Let the AI search our products |
| [`find_matching_products`](commerce-mcp-server/post-mcp-find-matching-products.md) | Let the AI find products that go well together |
| [`get_product_reviews`](commerce-mcp-server/post-mcp-get-product-reviews.md) | Let the AI read the reviews of a product |

## api-gateway

| API | What it does |
|---|---|
| [`GET /internal/checkouts`](api-gateway/get-internal-checkouts.md) | See how many checkouts failed |

## If you change an API

Change its page in the same commit. For a new API, copy a page of the same service and use this file name:
the method and the address without `/api`, for example `POST /api/orders/{id}/cancellation` is
`post-orders-id-cancellation.md`. Then add a line to the list above.
