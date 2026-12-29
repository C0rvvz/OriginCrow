import { createRoot } from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import App from "./App.jsx";
import { SesionProvider } from "./contexto/SesionContext.jsx";

// Sin StrictMode: la tienda y el estudio manejan animaciones y escuchas propias,
// y montarlos dos veces en desarrollo duplicaría la pantalla de carga y el visor 3D.
// Los estilos los pone cada área (tienda, panel, estudio) al entrar.
createRoot(document.getElementById("root")).render(
  <BrowserRouter>
    <SesionProvider>
      <App />
    </SesionProvider>
  </BrowserRouter>
);
