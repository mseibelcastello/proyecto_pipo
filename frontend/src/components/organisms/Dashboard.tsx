"use client";

import { useEffect, useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import BarraCarga from "@/components/atoms/BarraCarga";
import Opcion from "@/components/molecules/Opcion";
import TarjetaDato from "@/components/molecules/TarjetaDato";
import { formatearPrecio } from "@/lib/formato";
import { resumirProductos, type Resumen } from "@/lib/resumen";
import { getProductos } from "@/services/api";
import styles from "@/styles/organisms/Dashboard.module.css";
import UltimosProductos from "./UltimosProductos";

type Estado = { tipo: "cargando" } | { tipo: "error" } | { tipo: "listo"; resumen: Resumen };

// Pantalla de inicio: cifras generales y los últimos productos cargados.
export default function Dashboard() {
  const [estado, setEstado] = useState<Estado>({ tipo: "cargando" });

  useEffect(() => {
    getProductos()
      .then((productos) => setEstado({ tipo: "listo", resumen: resumirProductos(productos) }))
      .catch(() => setEstado({ tipo: "error" }));
  }, []);

  return (
    <div>
      <h2 className={styles.titulo}>Panel</h2>

      <div className={styles.acceso}>
        <Opcion href="/stock" titulo="Stock de hoy" descripcion="Cargar cuántas pizzas y empanadas hay para vender" />
      </div>

      {estado.tipo === "cargando" && <BarraCarga descripcion="Cargando el panel" />}

      {estado.tipo === "error" && (
        <Aviso variante="error">
          No se pudo cargar el panel. Revisá que el backend esté corriendo y recargá la página.
        </Aviso>
      )}

      {estado.tipo === "listo" && (
        <>
          <div className={styles.datos}>
            <TarjetaDato etiqueta="Productos" valor={estado.resumen.total} />
            <TarjetaDato etiqueta="Pizzas" valor={estado.resumen.pizzas} color="tomate" />
            <TarjetaDato etiqueta="Empanadas" valor={estado.resumen.empanadas} color="corteza" />
            <TarjetaDato
              etiqueta="Precio promedio"
              valor={
                estado.resumen.precioPromedio === null
                  ? "Sin datos"
                  : formatearPrecio(estado.resumen.precioPromedio)
              }
              color="albahaca"
            />
          </div>
          <UltimosProductos productos={estado.resumen.ultimos} />
        </>
      )}
    </div>
  );
}
