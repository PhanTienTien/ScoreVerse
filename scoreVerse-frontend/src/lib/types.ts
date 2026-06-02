// ─── Auth ────────────────────────────────────────────────────────────────────

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  tokenType: string;
}

export interface UserProfile {
  id: string;
  email: string;
  role: "ADMIN" | "CUSTOMER";
  status: "ACTIVE" | "DISABLED";
  createdAt: string;
}

export interface AdminUserSummary {
  id: string;
  email: string;
  role: "ADMIN" | "CUSTOMER";
  status: "ACTIVE" | "DISABLED";
  createdAt: string;
  hasPro: boolean;
  planName: string | null;
  subscriptionStatus: string | null;
  subscriptionEnd: string | null;
}

// ─── Catalog ─────────────────────────────────────────────────────────────────

export type ProductType = "SHEET_MUSIC" | "AUDIO" | "BUNDLE" | "VIDEO_STUB" | "COURSE_STUB";
export type ProductStatus = "DRAFT" | "PUBLISHED" | "ARCHIVED";
export type MediaType =
  | "PDF_ORIGINAL"
  | "PDF_PREVIEW_PAGE"
  | "AUDIO_PREVIEW"
  | "AUDIO_FULL"
  | "THUMBNAIL"
  | "IMAGE_PREVIEW";

export interface MediaAsset {
  id: string;
  mediaType: MediaType;
  publicUrl: string | null;
  processingStatus: "PENDING" | "READY" | "FAILED";
  durationSeconds: number | null;
  previewConfig: Record<string, unknown> | null;
}

export interface Variant {
  id: string;
  sku: string;
  title: string;
  priceAmount: number;
  currency: string;
  instrument: string | null;
  genre: string | null;
  difficulty: string | null;
  musicalKey: string | null;
  sortOrder: number;
  mediaAssets: MediaAsset[] | null;
}

export interface ProductSummary {
  id: string;
  slug: string;
  title: string;
  description: string | null;
  productType: ProductType;
  previewEnabled: boolean;
  liturgicalPosition: string | null;
  tags: string[];
  minPriceAmount: number | null;
  currency: string | null;
  thumbnailUrl: string | null;
  firstVariantId: string | null;
  // Admin-only (null in public API)
  status: ProductStatus | null;
  visibility: "PUBLIC" | "HIDDEN" | null;
  updatedAt: string | null;
}

export interface ProductDetail extends ProductSummary {
  status: ProductStatus;
  visibility: "PUBLIC" | "HIDDEN";
  variants: Variant[];
  updatedAt: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

// ─── Cart ─────────────────────────────────────────────────────────────────────

export interface CartLine {
  id: string;
  variantId: string;
  variantSku: string;
  variantTitle: string;
  productTitle: string;
  productSlug: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
  currency: string;
}

export interface Cart {
  lines: CartLine[];
  subtotal: number;
  currency: string;
}

// ─── Checkout & Orders ───────────────────────────────────────────────────────

export interface CheckoutResponse {
  orderId: string;
  orderNumber: string;
  paymentId: string;
  vnpayPaymentUrl: string;
}

export type OrderStatus = "PENDING" | "PAID" | "FAILED" | "CANCELLED" | "REFUNDED";

export interface OrderSummary {
  id: string;
  orderNumber: string;
  orderType: "PURCHASE" | "SUBSCRIPTION";
  status: OrderStatus;
  totalAmount: number;
  currency: string;
  createdAt: string;
  paidAt: string | null;
}

export interface OrderItem {
  id: string;
  variantId: string;
  variantSku: string;
  variantTitle: string;
  productTitle: string;
  productSlug: string;
  instrument: string | null;
  genre: string | null;
  difficulty: string | null;
  lineType: "VARIANT" | "BUNDLE_CHILD";
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

export interface OrderDetail extends OrderSummary {
  items: OrderItem[];
  paymentStatus: string | null;
  gateway: string | null;
}

// ─── Subscription ────────────────────────────────────────────────────────────

export type BillingInterval = "MONTH" | "QUARTER" | "YEAR";
export type SubscriptionStatus = "PENDING_PAYMENT" | "ACTIVE" | "CANCELLED" | "EXPIRED";

export interface SubscriptionPlan {
  id: string;
  code: string;
  name: string;
  billingInterval: BillingInterval;
  priceAmount: number;
  currency: string;
}

export interface SubscriptionStatus_ {
  id: string;
  planCode: string;
  planName: string;
  billingInterval: BillingInterval;
  status: SubscriptionStatus;
  currentPeriodStart: string;
  currentPeriodEnd: string;
  cancelAtPeriodEnd: boolean;
}

export interface SubscriptionCheckoutResponse {
  subscriptionId: string;
  orderId: string;
  orderNumber: string;
  paymentId: string;
  paymentUrl: string;
}

// ─── Wishlist ────────────────────────────────────────────────────────────────

export interface WishlistItem {
  variantId: string;
  variantSku: string;
  variantTitle: string;
  productTitle: string;
  productSlug: string;
  priceAmount: number;
  addedAt: string;
}

// ─── CMS ─────────────────────────────────────────────────────────────────────

export interface CmsPage {
  id: string;
  slug: string;
  pageType: "ABOUT" | "BLOG" | "LANDING";
  title: string;
  body: string | null;
  metadata: Record<string, unknown> | null;
  published: boolean;
  publishedAt: string | null;
  updatedAt: string;
}

// ─── Dashboard ───────────────────────────────────────────────────────────────

export interface MonthlyRevenue {
  month: string;
  purchaseCount: number;
  productRevenue: number;
  subscriptionRevenue: number;
}

export interface TopProduct {
  title: string;
  slug: string;
  count: number;
  revenue: number | null;
}

export interface DashboardStats {
  totalPublishedProducts: number;
  totalPaidOrders: number;
  totalProductRevenue: number;
  totalSubscriptionRevenue: number;
  monthlyRevenue: MonthlyRevenue[];
  topSellingProducts: TopProduct[];
  topViewedProducts: TopProduct[];
}

// ─── Admin Request Types ──────────────────────────────────────────────────────

export interface CreateProductRequest {
  title: string;
  description?: string;
  productType: ProductType;
  slug?: string;
  previewEnabled?: boolean;
  tags?: string[];
  liturgicalPosition?: string;
}

export interface UpdateProductRequest {
  title?: string;
  description?: string;
  slug?: string;
  previewEnabled?: boolean;
  visibility?: "PUBLIC" | "HIDDEN";
  tags?: string[];
  liturgicalPosition?: string;
}

export interface CreateVariantRequest {
  sku: string;
  title: string;
  priceAmount: number;
  instrument?: string;
  genre?: string;
  difficulty?: string;
  musicalKey?: string;
  sortOrder?: number;
}

export interface UpdateVariantRequest {
  title?: string;
  priceAmount?: number;
  instrument?: string;
  genre?: string;
  difficulty?: string;
  musicalKey?: string;
  sortOrder?: number;
}

export interface CreateCmsPageRequest {
  slug: string;
  pageType: "ABOUT" | "BLOG" | "LANDING";
  title: string;
  body?: string;
}

export interface UpdateCmsPageRequest {
  slug?: string;
  pageType?: "ABOUT" | "BLOG" | "LANDING";
  title?: string;
  body?: string;
  published?: boolean;
}

// ─── Error ───────────────────────────────────────────────────────────────────

export interface ApiError {
  code: string;
  message: string;
}
