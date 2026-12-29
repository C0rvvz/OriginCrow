import { lazy, Suspense } from "react";
import { Route, Routes } from "react-router-dom";
import AreaTienda from "./componentes/AreaTienda";
import Tienda from "./paginas/Tienda";
import Cuenta from "./paginas/Cuenta";
import Pagar from "./paginas/Pagar";
import Pedido from "./paginas/Pedido";
import Verificar from "./paginas/Verificar";
import NoEncontrada from "./paginas/NoEncontrada";
import Privacidad from "./paginas/Privacidad";
import Terminos from "./paginas/Terminos";
import AvisoLegal from "./paginas/AvisoLegal";
import UsoIA from "./paginas/UsoIA";
import Recuperar from "./paginas/Recuperar";
import VerificaTuCorreo from "./paginas/VerificaTuCorreo";
import ConfirmarCorreo from "./paginas/ConfirmarCorreo";
// El panel solo se descarga cuando alguien entra a /admin; la tienda queda más liviana.
const AdminApp = lazy(() => import("./admin/AdminApp"));

export default function App() {
  return (
    <Routes>
      <Route path="/admin/*" element={<Suspense fallback={<div style={{ minHeight: "100vh", background: "#1a1a1a" }} />}><AdminApp /></Suspense>} />
      <Route element={<AreaTienda />}>
        <Route path="/" element={<Tienda />} />
        <Route path="/prenda/:slug" element={<Tienda />} />
        <Route path="/cuenta" element={<Cuenta />} />
        <Route path="/pagar" element={<Pagar />} />
        <Route path="/pedido/:id" element={<Pedido />} />
        <Route path="/verificar/:token" element={<Verificar />} />
        <Route path="/privacidad" element={<Privacidad />} />
        <Route path="/terminos" element={<Terminos />} />
        <Route path="/aviso-legal" element={<AvisoLegal />} />
        <Route path="/uso-ia" element={<UsoIA />} />
        <Route path="/recuperar" element={<Recuperar />} />
        <Route path="/verifica-tu-correo" element={<VerificaTuCorreo />} />
        <Route path="/verificar-correo" element={<ConfirmarCorreo />} />
        <Route path="*" element={<NoEncontrada />} />
      </Route>
    </Routes>
  );
}
