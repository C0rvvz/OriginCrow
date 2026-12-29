import { defineConfig } from "vitest/config";

// Pruebas unitarias del frontend (Vitest). Las de punta a punta siguen en Cypress.
export default defineConfig({
  test: {
    environment: "jsdom",
    include: ["src/**/*.test.{js,jsx}"],
    coverage: {
      provider: "v8",
      reporter: ["text-summary", "lcov"],
      include: ["src/lib/**"],
      reportsDirectory: "coverage",
    },
  },
});
