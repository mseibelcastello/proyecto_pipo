# Pipo: front

Front de Pipo en [Next.js](https://nextjs.org) 16 (App Router) con React 19 y TypeScript. La documentación completa del proyecto (cómo ejecutarlo, variables de entorno, API, seguridad y decisiones) está en el [README de la raíz](../README.md); acá va lo mínimo para trabajar en el front.

## Comandos

```bash
npm install      # solo la primera vez, y después de cada git pull que cambie paquetes
npm run dev      # http://localhost:3000 (necesita el backend en http://localhost:8080)
npm run build    # build de producción
npm start        # sirve el build
npm run lint
npm test         # tests con Vitest
```

Lo más cómodo es levantar todo junto con `./dev.sh` desde la raíz.

## Qué hay adentro

```
src/
├── app/         Páginas (App Router): /, /productos, /stock, /usuarios, /login, /registro, /recuperar, /verificar, /restablecer
├── components/  Atomic Design: atoms → molecules → organisms → templates
├── styles/      globals.css + un .module.css por componente (mismas carpetas que components/)
├── hooks/       useStock
├── lib/         Funciones puras: formato, resumen, permisos, navegacion, stock, csp
├── services/    api.ts (cambios, desde el navegador) y servidor.ts (lecturas, desde el servidor de Next)
├── types/       Tipos de la API, mantenidos a mano
└── proxy.ts     Redirige al login si no hay sesión y agrega la Content-Security-Policy
```

## Para tener en cuenta

- **Los datos se leen en el servidor.** Las pantallas son componentes de servidor que piden los datos con `services/servidor.ts` (reenvía la cookie de sesión). Para cambiar algo, los componentes de cliente usan `services/api.ts`. El navegador solo llama a `/api/...` en Next, que lo reenvía al backend (`rewrites` en `next.config.ts`).
- **Hay una CSP estricta con nonces** (`lib/csp.ts`, `proxy.ts`). Por eso **no se pueden usar estilos en línea** (`style={{…}}`) ni `dangerouslySetInnerHTML`, y todas las páginas se arman en cada pedido (no usamos `cacheComponents` ni prerenderizado parcial). Si una pantalla se ve rota o no responde, mirá primero la consola del navegador por bloqueos de CSP.
- **Los estilos son CSS Modules propios**, mobile first, con puntos de corte en 480, 768 y 1024 px.
- **El backend es quien manda en los permisos.** El front oculta lo que un rol no puede usar, pero la barrera real son los `403` del backend.
- **Next 16 cambió APIs y convenciones.** Antes de escribir código específico de Next, leer la guía correspondiente en `node_modules/next/dist/docs/` (ver `AGENTS.md`).

## Variables

| Variable | Por defecto | Uso |
|----------|-------------|-----|
| `API_URL` | `http://localhost:8080` | Dirección del backend vista desde el servidor de Next. En Docker es argumento de build (Next fija los rewrites al compilar). |
| `PIPO_DEV_ORIGINS` | — | Hostnames extra que pueden abrir el servidor de desarrollo, separados por coma. |

## Tests

Un `*.test.ts(x)` junto a cada archivo, con Vitest y Testing Library (`vitest.config.mts`). Los componentes que usan `next/navigation` o `services/api` se prueban simulándolos con `vi.mock`.
