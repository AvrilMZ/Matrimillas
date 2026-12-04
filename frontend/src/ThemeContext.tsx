/* eslint-disable react-refresh/only-export-components */
import React, { Dispatch, useCallback, useContext, useSyncExternalStore } from "react";

export type Theme = "dark" | "light";

const THEME_STORAGE_KEY = "theme";

const getSystemTheme = (): Theme => {
  if (typeof window !== "undefined" && window.matchMedia?.("(prefers-color-scheme: light)").matches) {
    return "light";
  }
  return "dark";
};

const getInitialTheme = (): Theme => {
  try {
    const stored = localStorage.getItem(THEME_STORAGE_KEY);
    if (stored === "dark" || stored === "light") return stored;
  } catch (error) {
    console.error(error);
  }
  return getSystemTheme();
};

const applyTheme = (theme: Theme) => {
  document.documentElement.dataset.theme = theme;
};

// Se aplica en la evaluación del módulo, antes del primer render, para evitar flash del tema.
let currentTheme: Theme = getInitialTheme();
applyTheme(currentTheme);

const listeners = new Set<() => void>();

const updateTheme = (theme: Theme) => {
  currentTheme = theme;
  try {
    localStorage.setItem(THEME_STORAGE_KEY, theme);
  } catch (error) {
    console.error(error);
  }
  applyTheme(theme);
  listeners.forEach((listener) => listener());
};

export const getTheme = () => currentTheme;

export const setTheme = (theme: Theme) => {
  updateTheme(theme);
};

export const ThemeProvider = ({ children }: React.PropsWithChildren) => {
  const theme = useSyncExternalStore(
    (listener) => {
      listeners.add(listener);
      return () => listeners.delete(listener);
    },
    () => currentTheme,
    () => "dark" as Theme,
  );
  const setState = useCallback<Dispatch<Theme>>(updateTheme, []);

  return <ThemeContext.Provider value={[theme, setState]}>{children}</ThemeContext.Provider>;
};

const ThemeContext = React.createContext<[Theme, Dispatch<Theme>] | null>(null);

export function useTheme() {
  const context = useContext(ThemeContext);
  if (context === null) {
    throw new Error("React tree should be wrapped in ThemeProvider");
  }
  return context;
}
