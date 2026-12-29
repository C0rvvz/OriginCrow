import { defineConfig } from "cypress";

export default defineConfig({
  // Cypress.env() queda apagado: los secretos se leen con cy.env() y lo público con Cypress.expose().
  allowCypressEnv: false,
  e2e: {
    baseUrl: "http://localhost:5173",
    expose: {
      apiUrl: "http://localhost:8080",
      // Tienda compilada detrás de nginx (Parte 6): docker compose up -d web
      webUrl: "http://localhost:8000"
    },
    specPattern: "cypress/e2e/**/*.cy.js",
    video: true,
    screenshotOnRunFailure: true
  }
});
