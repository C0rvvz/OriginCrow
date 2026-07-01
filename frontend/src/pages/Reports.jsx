import { useEffect, useState } from "react";
import apiClient from "../api/apiClient";

function Reports() {
  const [report, setReport] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    apiClient
      .get("/api/reports/summary")
      .then((response) => {
        setReport(response.data);
      })
      .catch((err) => {
        console.error("Error cargando reporte:", err);

        if (err.response) {
          setError(`Error ${err.response.status}: el backend respondió con error.`);
        } else if (err.request) {
          setError("No se pudo conectar con el API Gateway. Puede ser CORS o URL incorrecta.");
        } else {
          setError("Error inesperado al cargar el reporte.");
        }
      });
  }, []);

  if (error) {
    return <p className="error">{error}</p>;
  }

  if (!report) {
    return <p>Cargando reporte...</p>;
  }

  return (
    <div className="page">
      <h1>Dashboard Administrativo</h1>
      <p>Resumen general de Origin Crow</p>

      <div className="cards">
        <div className="card">
          <h3>Total ventas</h3>
          <p>{report.totalVentas}</p>
        </div>

        <div className="card">
          <h3>Valor total ventas</h3>
          <p>${report.valorTotalVentas}</p>
        </div>

        <div className="card">
          <h3>Prendas vendidas</h3>
          <p>{report.prendasVendidas}</p>
        </div>

        <div className="card">
          <h3>Prendas disponibles</h3>
          <p>{report.prendasDisponibles}</p>
        </div>

        <div className="card">
          <h3>Prendas en producción</h3>
          <p>{report.prendasEnProduccion}</p>
        </div>

        <div className="card">
          <h3>QR escaneados</h3>
          <p>{report.qrEscaneados}</p>
        </div>
      </div>

      <p className="message">{report.mensaje}</p>
    </div>
  );
}

export default Reports;