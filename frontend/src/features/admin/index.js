// All admin pages. router.jsx loads this file, and the styles, only for admins.
import "./admin.css";
import "./color.css"; // after admin.css, because it changes its colours
import "./tabs.css";
import "./charts.css";
import "./ask/ask.css";

export { AdminAiPage } from "./AdminAiPage.jsx";
export { AdminAlertsPage } from "./AdminAlertsPage.jsx";
export { AdminCategoriesPage } from "./AdminCategoriesPage.jsx";
export { AdminCouponsPage } from "./AdminCouponsPage.jsx";
export { AdminCustomersPage } from "./AdminCustomersPage.jsx";
export { AdminDeliveryPage } from "./AdminDeliveryPage.jsx";
export { AdminDocumentsPage } from "./AdminDocumentsPage.jsx";
export { AdminFailedMessagesPage } from "./AdminFailedMessagesPage.jsx";
export { AdminLayout } from "./AdminLayout.jsx";
export { AdminOrderPage } from "./AdminOrderPage.jsx";
export { AdminOrdersPage } from "./AdminOrdersPage.jsx";
export { AdminPaymentsPage } from "./AdminPaymentsPage.jsx";
export { AdminProductsPage } from "./AdminProductsPage.jsx";
export { AdminReportPage } from "./AdminReportPage.jsx";
export { AdminReturnReportPage } from "./AdminReturnReportPage.jsx";
export { AdminReturnsPage } from "./AdminReturnsPage.jsx";
export { AdminReviewsPage } from "./AdminReviewsPage.jsx";
export { AdminSearchPage } from "./AdminSearchPage.jsx";
export { AdminStockPage } from "./AdminStockPage.jsx";
export { AdminSupportPage } from "./AdminSupportPage.jsx";
export { CustomerPanel } from "./CustomerPanel.jsx";
export { DocumentPanel } from "./DocumentPanel.jsx";
export { PackingListPage } from "./PackingListPage.jsx";
export { ProductPanel } from "./ProductPanel.jsx";
export { AskPage } from "./ask/AskPage.jsx";
export { DashboardPage } from "./dashboard/DashboardPage.jsx";
export { BlocksPage } from "./safety/BlocksPage.jsx";
export { FlaggedAnswersPage } from "./safety/FlaggedAnswersPage.jsx";
export { PickedAnswersPage } from "./safety/PickedAnswersPage.jsx";
export { TestRunPage } from "./safety/TestRunPage.jsx";
export { TestRunsPage } from "./safety/TestRunsPage.jsx";
export { ToolCallsPage } from "./safety/ToolCallsPage.jsx";
