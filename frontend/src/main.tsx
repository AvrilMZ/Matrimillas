import { StrictMode } from "react";
import { createRoot } from "react-dom/client";

import { App } from "@/App";
import type {} from "@/WindowEnv";
import { configureZodErrorMap } from "@/config/zod-error-map";

import "./index.css";
import "./theme.css";

configureZodErrorMap();

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
