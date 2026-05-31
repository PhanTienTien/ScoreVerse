"use client";

import { create } from "zustand";
import { cartApi } from "@/lib/api-client";
import type { Cart } from "@/lib/types";

interface CartState {
  cart: Cart | null;
  isLoading: boolean;
  fetchCart: () => Promise<void>;
  addItem: (variantId: string, quantity?: number) => Promise<void>;
  updateItem: (lineId: string, quantity: number) => Promise<void>;
  removeItem: (lineId: string) => Promise<void>;
  clearLocalCart: () => void;
}

const emptyCart: Cart = { lines: [], subtotal: 0, currency: "VND" };

export const useCartStore = create<CartState>((set) => ({
  cart: null,
  isLoading: false,

  fetchCart: async () => {
    set({ isLoading: true });
    try {
      const cart = await cartApi.getCart();
      set({ cart, isLoading: false });
    } catch {
      set({ cart: emptyCart, isLoading: false });
    }
  },

  addItem: async (variantId, quantity = 1) => {
    const cart = await cartApi.addItem(variantId, quantity);
    set({ cart });
  },

  updateItem: async (lineId, quantity) => {
    const cart = await cartApi.updateItem(lineId, quantity);
    set({ cart });
  },

  removeItem: async (lineId) => {
    const cart = await cartApi.removeItem(lineId);
    set({ cart });
  },

  clearLocalCart: () => set({ cart: emptyCart }),
}));
