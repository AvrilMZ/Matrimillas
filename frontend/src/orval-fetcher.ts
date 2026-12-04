import { getTokenState, setTokenState } from "@/TokenContext";

import { refresh } from "./api/model";
import { TokenDTO, TokenDTOOutput } from "./api/schemas";

let refreshPromise: Promise<TokenDTOOutput> | null = null;

export const orvalFetcher: typeof globalThis.fetch = async (input, init) => {
  const response = await requestWithAccessToken(input, init);

  if (isRefreshRequest(input) || !(await isInvalidTokenResponse(response))) {
    return response;
  }
  // Sin sesión no hay nada que refrescar: devolvemos el error tal cual
  if (getTokenState().state === "LOGGED_OUT") {
    return response;
  }

  try {
    const tokens = await refreshAccessToken();
    return requestWithAccessToken(input, init, tokens.accessToken);
  } catch {
    return response; // el catch de refreshAccessToken ya dejó el estado en LOGGED_OUT
  }
};

async function requestWithAccessToken(input: RequestInfo | URL, init?: RequestInit, accessToken?: string) {
  const headers = new Headers(init?.headers);
  const tokenState = getTokenState();
  const token = accessToken ?? (tokenState.state === "LOGGED_IN" ? tokenState.tokens.accessToken : undefined);
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }
  return fetch(input, { ...init, headers });
}

async function refreshAccessToken(): Promise<TokenDTOOutput> {
  if (refreshPromise) {
    return refreshPromise;
  }

  const tokenState = getTokenState();
  if (tokenState.state !== "LOGGED_IN") {
    throw new Error("Authentication required");
  }

  if (!tokenState.tokens.refreshToken) {
    throw new Error("Refresh token unavailable");
  }

  refreshPromise = refresh({ refreshToken: tokenState.tokens.refreshToken }, undefined, fetch)
    .then((response) => {
      const tokens = TokenDTO.parse(response.data);
      setTokenState({ state: "LOGGED_IN", tokens, rememberMe: tokenState.rememberMe });
      return tokens;
    })
    .catch((error) => {
      setTokenState({ state: "LOGGED_OUT" });
      throw error;
    })
    .finally(() => {
      refreshPromise = null;
    });

  setTokenState({ state: "REFRESHING", tokenPromise: refreshPromise, rememberMe: tokenState.rememberMe });
  return refreshPromise;
}

function isRefreshRequest(input: RequestInfo | URL) {
  return input.toString().endsWith("/sessions");
}

async function isInvalidTokenResponse(response: Response) {
  if (response.status === 401) return true;
  if (response.status !== 403) return false;
  const body = await response
    .clone()
    .json()
    .catch(() => null);
  return body?.type !== "urn:product-example:problem:missing-permissions";
}
