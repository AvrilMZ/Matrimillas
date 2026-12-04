/* eslint-disable react-refresh/only-export-components */
import React, { Dispatch, useCallback, useContext, useSyncExternalStore } from "react";

import { TokenDTO, TokenDTOOutput } from "./api/schemas";

const TOKEN_STORAGE_KEY = "tokens";

export type TokenContextData =
  | { state: "LOGGED_OUT" }
  | { state: "REFRESHING"; tokenPromise: Promise<TokenDTOOutput>; rememberMe: boolean }
  | { state: "LOGGED_IN"; tokens: TokenDTOOutput; rememberMe: boolean };

const getInitialTokenState = (): TokenContextData => {
  const storedData = localStorage.getItem(TOKEN_STORAGE_KEY);
  if (storedData) {
    try {
      return { state: "LOGGED_IN", tokens: TokenDTO.parse(JSON.parse(storedData)), rememberMe: true };
    } catch (error) {
      console.error(error);
    }
  }
  return { state: "LOGGED_OUT" };
};

let currentState: TokenContextData = getInitialTokenState();
const listeners = new Set<() => void>();

const updateTokenState = (state: TokenContextData) => {
  currentState = state;
  if (state.state === "LOGGED_IN" && state.rememberMe) {
    localStorage.setItem(TOKEN_STORAGE_KEY, JSON.stringify(state.tokens));
  } else if (state.state === "LOGGED_OUT" || (state.state === "LOGGED_IN" && !state.rememberMe)) {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
  }
  listeners.forEach((listener) => listener());
};

export const getTokenState = () => currentState;

export const setTokenState = (state: TokenContextData) => {
  updateTokenState(state);
};

export const TokenProvider = ({ children }: React.PropsWithChildren) => {
  const state = useSyncExternalStore(
    (listener) => {
      listeners.add(listener);
      return () => listeners.delete(listener);
    },
    () => currentState,
    () => ({ state: "LOGGED_OUT" as const }),
  );
  const setState = useCallback<Dispatch<TokenContextData>>(updateTokenState, []);

  return <TokenContext.Provider value={[state, setState]}>{children}</TokenContext.Provider>;
};

const TokenContext = React.createContext<[TokenContextData, Dispatch<TokenContextData>] | null>(null);

export function useToken() {
  const context = useContext(TokenContext);
  if (context === null) {
    throw new Error("React tree should be wrapped in TokenProvider");
  }
  return context;
}
