import type {
  AdminUserSummary,
  Cart,
  CartLine,
  CheckoutResponse,
  CmsPage,
  CreateCmsPageRequest,
  CreateProductRequest,
  CreateVariantRequest,
  DashboardStats,
  MediaAsset,
  OrderDetail,
  OrderSummary,
  PageResponse,
  ProductDetail,
  ProductSummary,
  SubscriptionCheckoutResponse,
  SubscriptionPlan,
  SubscriptionStatus_,
  TokenResponse,
  UpdateCmsPageRequest,
  UpdateProductRequest,
  UpdateVariantRequest,
  UserProfile,
  Variant,
  WishlistItem,
} from "@/lib/types";

const BASE = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080";

// ─── Token storage ────────────────────────────────────────────────────────────

const TOKEN_KEY = "sv_access_token";
const REFRESH_KEY = "sv_refresh_token";

export const tokenStorage = {
  getAccess: () => (typeof window !== "undefined" ? localStorage.getItem(TOKEN_KEY) : null),
  getRefresh: () => (typeof window !== "undefined" ? localStorage.getItem(REFRESH_KEY) : null),
  set: (access: string, refresh: string) => {
    localStorage.setItem(TOKEN_KEY, access);
    localStorage.setItem(REFRESH_KEY, refresh);
  },
  clear: () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_KEY);
  },
};

// ─── Core fetch ───────────────────────────────────────────────────────────────

class ApiClientError extends Error {
  constructor(
    public code: string,
    message: string,
    public status: number
  ) {
    super(message);
    this.name = "ApiClientError";
  }
}

let isRefreshing = false;
let refreshQueue: Array<(token: string | null) => void> = [];

async function refreshTokens(): Promise<string | null> {
  const refresh = tokenStorage.getRefresh();
  if (!refresh) return null;
  try {
    const res = await fetch(`${BASE}/api/v1/auth/refresh`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ refreshToken: refresh }),
    });
    if (!res.ok) {
      tokenStorage.clear();
      return null;
    }
    const data: TokenResponse = await res.json();
    tokenStorage.set(data.accessToken, data.refreshToken);
    return data.accessToken;
  } catch {
    tokenStorage.clear();
    return null;
  }
}

async function request<T>(
  path: string,
  options: RequestInit = {},
  retry = true
): Promise<T> {
  const access = tokenStorage.getAccess();
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
    ...(options.headers as Record<string, string>),
  };
  if (access) headers["Authorization"] = `Bearer ${access}`;

  const res = await fetch(`${BASE}${path}`, { ...options, headers });

  if (res.status === 401 && retry) {
    if (isRefreshing) {
      return new Promise((resolve, reject) => {
        refreshQueue.push((token) => {
          if (token) {
            resolve(request<T>(path, options, false));
          } else {
            reject(new ApiClientError("AUTH_INVALID", "Session expired", 401));
          }
        });
      });
    }
    isRefreshing = true;
    const newToken = await refreshTokens();
    isRefreshing = false;
    refreshQueue.forEach((cb) => cb(newToken));
    refreshQueue = [];
    if (newToken) return request<T>(path, options, false);
    throw new ApiClientError("AUTH_INVALID", "Session expired, please login again", 401);
  }

  if (!res.ok) {
    let errorData = { code: "UNKNOWN_ERROR", message: res.statusText };
    try {
      errorData = await res.json();
    } catch {}
    throw new ApiClientError(errorData.code, errorData.message, res.status);
  }

  if (res.status === 204) return undefined as T;
  return res.json() as Promise<T>;
}

// ─── Auth ─────────────────────────────────────────────────────────────────────

export const authApi = {
  login: (email: string, password: string) =>
    request<TokenResponse>("/api/v1/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    }),

  register: (email: string, password: string) =>
    request<TokenResponse>("/api/v1/auth/register", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    }),

  logout: (refreshToken: string) =>
    request<void>("/api/v1/auth/logout", {
      method: "POST",
      body: JSON.stringify({ refreshToken }),
    }),

  me: () => request<UserProfile>("/api/v1/me"),
};

// ─── Catalog ─────────────────────────────────────────────────────────────────

export interface ProductSearchParams {
  q?: string;
  instrument?: string;
  genre?: string;
  difficulty?: string;
  key?: string;
  tag?: string;
  liturgicalPosition?: string;
  page?: number;
  size?: number;
}

export const catalogApi = {
  listProducts: (params: ProductSearchParams = {}) => {
    const qs = new URLSearchParams();
    if (params.q) qs.set("q", params.q);
    if (params.instrument) qs.set("instrument", params.instrument);
    if (params.genre) qs.set("genre", params.genre);
    if (params.difficulty) qs.set("difficulty", params.difficulty);
    if (params.key) qs.set("key", params.key);
    if (params.tag) qs.set("tag", params.tag);
    if (params.liturgicalPosition) qs.set("liturgicalPosition", params.liturgicalPosition);
    qs.set("page", String(params.page ?? 0));
    qs.set("size", String(params.size ?? 20));
    return request<PageResponse<ProductSummary>>(`/api/v1/products?${qs}`);
  },

  getProduct: (slug: string) =>
    request<ProductDetail>(`/api/v1/products/${slug}`),

  recordView: (slug: string) =>
    fetch(`${BASE}/api/v1/products/${slug}/view`, { method: "POST" }).catch(() => {}),

  getVariant: (slug: string, sku: string) =>
    request<Variant>(`/api/v1/products/${slug}/variants/${sku}`),
};

// ─── Cart ─────────────────────────────────────────────────────────────────────

export const cartApi = {
  getCart: () => request<Cart>("/api/v1/cart"),

  addItem: (variantId: string, quantity = 1) =>
    request<Cart>("/api/v1/cart/items", {
      method: "POST",
      body: JSON.stringify({ variantId, quantity }),
    }),

  updateItem: (lineId: string, quantity: number) =>
    request<Cart>(`/api/v1/cart/items/${lineId}`, {
      method: "PATCH",
      body: JSON.stringify({ quantity }),
    }),

  removeItem: (lineId: string) =>
    request<Cart>(`/api/v1/cart/items/${lineId}`, { method: "DELETE" }),
};

// ─── Checkout & Orders ───────────────────────────────────────────────────────

export const commerceApi = {
  checkout: () =>
    request<CheckoutResponse>("/api/v1/checkout", { method: "POST" }),

  listOrders: () => request<OrderSummary[]>("/api/v1/orders"),

  getOrder: (id: string) => request<OrderDetail>(`/api/v1/orders/${id}`),
};

// ─── Subscription ────────────────────────────────────────────────────────────

export const subscriptionApi = {
  listPlans: () => request<SubscriptionPlan[]>("/api/v1/subscription/plans"),

  mySubscription: async (): Promise<SubscriptionStatus_ | null> => {
    try {
      return (await request<SubscriptionStatus_>("/api/v1/subscription/me")) ?? null;
    } catch (err) {
      // 404 = user has no subscription — not an error condition
      if (err instanceof ApiClientError && err.status === 404) return null;
      throw err;
    }
  },

  checkout: (planCode: string) =>
    request<SubscriptionCheckoutResponse>("/api/v1/subscription/checkout", {
      method: "POST",
      body: JSON.stringify({ planCode }),
    }),

  cancel: () =>
    request<SubscriptionStatus_>("/api/v1/subscription/cancel", { method: "POST" }),
};

// ─── Wishlist ────────────────────────────────────────────────────────────────

export const wishlistApi = {
  list: () => request<WishlistItem[]>("/api/v1/wishlist"),

  add: (variantId: string) =>
    request<void>(`/api/v1/wishlist/${variantId}`, { method: "PUT" }),

  remove: (variantId: string) =>
    request<void>(`/api/v1/wishlist/${variantId}`, { method: "DELETE" }),
};

// ─── Media ───────────────────────────────────────────────────────────────────

export const mediaUrl = {
  preview: (assetId: string) => `${BASE}/api/v1/media/${assetId}/preview`,
  stream: (assetId: string) => {
    const token = tokenStorage.getAccess();
    const base = `${BASE}/api/v1/media/${assetId}/stream`;
    return token ? `${base}?token=${encodeURIComponent(token)}` : base;
  },
  download: (assetId: string) => `${BASE}/api/v1/media/${assetId}/download`,
};

// ─── CMS ─────────────────────────────────────────────────────────────────────

export const cmsApi = {
  getPage: (slug: string) => request<CmsPage>(`/api/v1/cms/pages/${slug}`),
};

// ─── Admin ───────────────────────────────────────────────────────────────────

async function uploadFile<T>(path: string, formData: FormData): Promise<T> {
  const access = tokenStorage.getAccess();
  const headers: Record<string, string> = {};
  if (access) headers["Authorization"] = `Bearer ${access}`;
  const res = await fetch(`${BASE}${path}`, { method: "POST", headers, body: formData });
  if (!res.ok) {
    const err = await res.json().catch(() => ({ code: "UPLOAD_FAILED", message: res.statusText }));
    throw new ApiClientError(err.code ?? "UPLOAD_FAILED", err.message ?? res.statusText, res.status);
  }
  return res.json();
}

export const adminApi = {
  // Products
  listProducts: (page = 0, size = 20, q?: string, status?: string, liturgicalPosition?: string) => {
    const qs = new URLSearchParams({ page: String(page), size: String(size) });
    if (q) qs.set("q", q);
    if (status) qs.set("status", status);
    if (liturgicalPosition) qs.set("liturgicalPosition", liturgicalPosition);
    return request<PageResponse<ProductSummary>>(`/api/v1/admin/products?${qs}`);
  },

  getProduct: (id: string) =>
    request<ProductDetail>(`/api/v1/admin/products/${id}`),

  createProduct: (data: CreateProductRequest) =>
    request<ProductDetail>("/api/v1/admin/products", {
      method: "POST",
      body: JSON.stringify(data),
    }),

  updateProduct: (id: string, data: UpdateProductRequest) =>
    request<ProductDetail>(`/api/v1/admin/products/${id}`, {
      method: "PATCH",
      body: JSON.stringify(data),
    }),

  publishProduct: (id: string) =>
    request<ProductDetail>(`/api/v1/admin/products/${id}/publish`, { method: "POST" }),

  unpublishProduct: (id: string) =>
    request<ProductDetail>(`/api/v1/admin/products/${id}/unpublish`, { method: "POST" }),

  // Variants
  createVariant: (productId: string, data: CreateVariantRequest) =>
    request<Variant>(`/api/v1/admin/products/${productId}/variants`, {
      method: "POST",
      body: JSON.stringify(data),
    }),

  updateVariant: (variantId: string, data: UpdateVariantRequest) =>
    request<Variant>(`/api/v1/admin/variants/${variantId}`, {
      method: "PATCH",
      body: JSON.stringify(data),
    }),

  // Media
  uploadMedia: (variantId: string, mediaType: string, file: File): Promise<MediaAsset> => {
    const fd = new FormData();
    fd.append("mediaType", mediaType);
    fd.append("file", file);
    return uploadFile<MediaAsset>(`/api/v1/admin/variants/${variantId}/media/upload`, fd);
  },

  deleteMedia: (assetId: string) =>
    request<void>(`/api/v1/admin/media/${assetId}`, { method: "DELETE" }),

  deleteProduct: (id: string) =>
    request<void>(`/api/v1/admin/products/${id}`, { method: "DELETE" }),

  deleteVariant: (productId: string, variantId: string) =>
    request<void>(`/api/v1/admin/products/${productId}/variants/${variantId}`, { method: "DELETE" }),

  deleteCmsPage: (id: string) =>
    request<void>(`/api/v1/admin/cms/pages/${id}`, { method: "DELETE" }),

  // Orders
  getDashboardStats: () =>
    request<DashboardStats>(`/api/v1/admin/dashboard/stats`),

  listAllOrders: (page = 0, size = 20, orderType?: string, status?: string, from?: string, to?: string) => {
    const qs = new URLSearchParams({ page: String(page), size: String(size) });
    if (orderType) qs.set("orderType", orderType);
    if (status) qs.set("status", status);
    if (from) qs.set("from", from);
    if (to) qs.set("to", to);
    return request<PageResponse<OrderSummary>>(`/api/v1/admin/orders?${qs}`);
  },

  getAdminOrder: (id: string) =>
    request<OrderDetail>(`/api/v1/admin/orders/${id}`),

  refundOrder: (id: string) =>
    request<OrderDetail>(`/api/v1/admin/orders/${id}/refund`, { method: "POST" }),

  confirmPayment: (id: string) =>
    request<OrderDetail>(`/api/v1/admin/orders/${id}/confirm-payment`, { method: "POST" }),

  // Users
  listUsers: (page = 0, size = 20, params?: {
    q?: string; role?: string; planCode?: string; from?: string; to?: string;
  }) => {
    const qs = new URLSearchParams({ page: String(page), size: String(size) });
    if (params?.q) qs.set("q", params.q);
    if (params?.role) qs.set("role", params.role);
    if (params?.planCode) qs.set("planCode", params.planCode);
    if (params?.from) qs.set("from", params.from);
    if (params?.to) qs.set("to", params.to);
    return request<PageResponse<AdminUserSummary>>(`/api/v1/admin/users?${qs}`);
  },

  createUser: (data: { email: string; password: string; role?: string }) =>
    request<UserProfile>("/api/v1/admin/users", {
      method: "POST",
      body: JSON.stringify(data),
    }),

  updateUser: (id: string, data: { email?: string; role?: string; status?: string; newPassword?: string }) =>
    request<UserProfile>(`/api/v1/admin/users/${id}`, {
      method: "PATCH",
      body: JSON.stringify(data),
    }),

  deleteUser: (id: string) =>
    request<void>(`/api/v1/admin/users/${id}`, { method: "DELETE" }),

  updateUserStatus: (id: string, status: "ACTIVE" | "DISABLED") =>
    request<UserProfile>(`/api/v1/admin/users/${id}/status`, {
      method: "PATCH",
      body: JSON.stringify({ status }),
    }),

  updateUserRole: (id: string, role: "ADMIN" | "CUSTOMER") =>
    request<UserProfile>(`/api/v1/admin/users/${id}/role`, {
      method: "PATCH",
      body: JSON.stringify({ role }),
    }),

  // CMS
  listCmsPages: () => request<CmsPage[]>("/api/v1/admin/cms/pages"),

  createCmsPage: (data: CreateCmsPageRequest) =>
    request<CmsPage>("/api/v1/admin/cms/pages", {
      method: "POST",
      body: JSON.stringify(data),
    }),

  updateCmsPage: (id: string, data: UpdateCmsPageRequest) =>
    request<CmsPage>(`/api/v1/admin/cms/pages/${id}`, {
      method: "PATCH",
      body: JSON.stringify(data),
    }),
};

export { ApiClientError };
