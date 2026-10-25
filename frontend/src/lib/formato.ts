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

const MINUTO = 60_000;
const HORA = 60 * MINUTO;
const DIA = 24 * HORA;

// El momento actual, en milisegundos. Va en una función aparte porque leer el reloj dentro de un componente lo
// marca el lint como impuro; acá se usa en componentes de servidor, que se calculan de nuevo en cada carga.
export function ahoraEnMilisegundos(): number {
  return Date.now();
}

// Cuándo vence (o venció) un link, dicho en palabras: "Vence en 18 h", "Venció hace 2 días".
export function describirVencimiento(venceEn: number, ahora: number): { texto: string; vencido: boolean } {
  const falta = venceEn - ahora;

  if (falta >= 0) {
    return {
      texto: falta >= HORA ? `Vence en ${Math.floor(falta / HORA)} h` : `Vence en ${Math.max(1, Math.ceil(falta / MINUTO))} min`,
      vencido: false,
    };
  }

  const paso = -falta;
  let hace: string;
  if (paso < MINUTO) {
    hace = "hace un momento";
  } else if (paso < HORA) {
    hace = `hace ${Math.floor(paso / MINUTO)} min`;
  } else if (paso < DIA) {
    hace = `hace ${Math.floor(paso / HORA)} h`;
  } else {
    const dias = Math.floor(paso / DIA);
    hace = `hace ${dias} ${dias === 1 ? "día" : "días"}`;
  }
  return { texto: `Venció ${hace}`, vencido: true };
}
