import { QueryClientProvider } from "@tanstack/react-query";
import { ReactQueryDevtools } from "@tanstack/react-query-devtools";

import { Navigation } from "@/Navigation";
import { ThemeProvider } from "@/ThemeContext";
import { TokenProvider } from "@/TokenContext";
import { appQueryClient } from "@/config/app-query-client";

export function App() {
  return (
    <QueryClientProvider client={appQueryClient}>
      <ReactQueryDevtools />
      <TokenProvider>
        <ThemeProvider>
          <Navigation />
        </ThemeProvider>
      </TokenProvider>
    </QueryClientProvider>
  );
}
