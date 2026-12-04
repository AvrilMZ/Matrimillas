import { defineConfig } from "orval";

export default defineConfig({
  api: {
    input: "./api-docs.json",
    output: {
      mode: "tags-operations",
      namingConvention: "PascalCase",
      target: "src/api/model",
      client: "react-query",
      schemas: {
        path: "src/api/schemas",
        type: "zod",
      },
      baseUrl: {
        runtime: "window._env_.baseApiUrl || import.meta.env.VITE_BASE_API_URL",
      },
      override: {
        zod: {
          generateReusableSchemas: true,
        },
        fetch: {
          useRuntimeFetcher: true,
          forceSuccessResponse: true,
        },
      },
    },
  },
});
