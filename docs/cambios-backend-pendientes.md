# Cambios en el backend — celular, coordinacion de pago e indicador de pago

Formato acordado para el celular: `+54` seguido de 10 u 11 digitos, sin 0, sin 15 y sin el 9 de celular (ej.: `+543541607055`). El 9 solo se agrega en el frontend al armar el enlace `wa.me/549...`.

## Implementados

1. **Celular obligatorio al confirmar (RN30).** `PedidoServiceImpl.crearPedido` rechaza el pedido si el celular falta o no cumple `^\+54[1-8]\d{9,10}$`.
2. **Datos del cliente en el pedido.** `PedidoResponseDTO` devuelve `usuarioNombre`, `usuarioApellido`, `usuarioMail` y `usuarioCelular`. El cliente solo recibe sus propios pedidos; el administrador los usa para coordinar el pago.
3. **Indicador de pago (RN32).**
   - `Pedido.pagado` (BOOLEAN, NOT NULL, DEFAULT FALSE), incluido en `PedidoResponseDTO`.
   - `PATCH /api/pedidos/{id}/pagado`, solo `ADMINISTRADOR` (regla en `SecurityConfig`).
   - `cancelarPedido` rechaza los pedidos pagados, y `marcarComoPagado` rechaza los cancelados.
   - La columna ya se agrego en Supabase con `ALTER TABLE pedidos ADD COLUMN IF NOT EXISTS pagado BOOLEAN NOT NULL DEFAULT FALSE;`. El dump `database/dumps/descanso_by_gi.sql` tambien la incluye.
4. **Mensajes del registro.** `UsuarioRequestDTO` ya no dice "20 caracteres" (el limite es 30) y se corrigio "tenre" por "tener".

## Pendientes

1. **Validar el formato del celular en los DTO de usuario** (`UsuarioRequestDTO`, `UsuarioEditDTO`) con `@Pattern(regexp = "^$|^\\+54[1-8]\\d{9,10}$")`.
   - **No se implemento a proposito:** las pantallas de Registro, Mi perfil y Gestion de usuarios todavia envian el celular tal como lo escribe la persona (por ejemplo, `3541 607055`). Con esa validacion, esos formularios empezarian a fallar.
   - Primero hay que aplicar en esas pantallas la misma normalizacion del checkout. Mientras tanto, el checkout vuelve a pedir el celular cuando el guardado no es valido.
