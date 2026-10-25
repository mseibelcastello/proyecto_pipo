const formatoPesos = new Intl.NumberFormat("es-AR", {
  style: "currency",
  currency: "ARS",
  maximumFractionDigits: 0,
});

const formatoFecha = new Intl.DateTimeFormat("es-AR", { dateStyle: "full" });

export function formatearPrecio(precio: number): string {
  return formatoPesos.format(precio);
}

// "2026-10-24" -> "sábado, 24 de octubre de 2026". Se arma con año, mes y día a mano: new Date("2026-10-24")
// se interpreta en UTC y en la Argentina mostraría el día anterior.
export function formatearFecha(fecha: string): string {
  const [anio, mes, dia] = fecha.split("-").map(Number);
  return formatoFecha.format(new Date(anio, mes - 1, dia));
}
