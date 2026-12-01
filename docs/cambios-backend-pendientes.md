# Cambios pendientes en el backend — celular y coordinacion de pago

Estos cambios **no estan implementados**. Surgen de la tarea que agrego el celular obligatorio en el checkout y la coordinacion de pago por WhatsApp (enlace `wa.me`) en el panel de administracion. Hoy todo se resuelve en el frontend, sin cambios en Java. Ninguno de estos cambios requiere servicios pagos ni dependencias nuevas.

Formato acordado para el celular: `+54` seguido de 10 u 11 digitos, sin 0, sin 15 y sin el 9 de celular (ej.: `+543541607055`). El 9 solo se agrega en el frontend al armar el enlace `wa.me/549...`.

## 1. Validar el celular obligatorio en `PedidoServiceImpl` (RN30)

- **Donde:** `service/pedidos/PedidoServiceImpl.java`, metodo `crearPedido`.
- **Que:** antes de crear el pedido, si `usuario.getCelular()` es nulo, esta en blanco o no cumple `^\+54[1-8]\d{9,10}$` (sin 0 ni 9 despues del 54), lanzar `BadRequestException("Cargá un celular válido para confirmar el pedido")`.
- **Por que:** hoy la regla solo la aplica la interfaz web. Quien llame a `POST /api/pedidos` directamente (Swagger, Postman) puede crear pedidos sin celular.

## 2. Devolver el celular del usuario en la respuesta de pedidos

- **Donde:** `dto/pedido/PedidoResponseDTO.java`, metodo `fromEntidad`.
- **Que:** agregar `usuarioNombre`, `usuarioApellido` y `usuarioCelular`, tomados de `pedido.getUsuario()`.
- **Por que:** hoy el panel cruza `usuarioId` con `GET /api/usuarios`. Ese listado solo trae usuarios activos, asi que en los pedidos de clientes dados de baja no se puede ver el celular. Ademas, obliga a descargar todos los usuarios para ver la lista de pedidos.
- **A tener en cuenta:** este DTO tambien lo recibe el cliente en sus propios pedidos. Ahi solo veria sus propios datos, pero conviene confirmarlo como decision de privacidad. Cuando este disponible, el frontend puede dejar de llamar a `GET /api/usuarios` en Gestion de pedidos.

## 3. Validar el formato del celular en los DTO de usuario

- **Donde:** `dto/usuarios/UsuarioRequestDTO.java` y `dto/usuarios/UsuarioEditDTO.java`, campo `celular`.
- **Que:** agregar `@Pattern(regexp = "^$|^\\+54[1-8]\\d{9,10}$")` (el vacio se mantiene porque el celular es opcional en el registro), o normalizar en el servicio con los mismos pasos del checkout antes de validar.
- **Por que:** hoy se acepta cualquier texto de hasta 30 caracteres. Los numeros cargados desde el registro, el perfil o Gestion de usuarios pueden quedar con otro formato, y el panel no puede armar el enlace de WhatsApp con ellos.

## 4. Corregir el mensaje de validacion del registro

- **Donde:** `dto/usuarios/UsuarioRequestDTO.java`, lineas 33-34.
- **Que:** el comentario y el mensaje dicen "20 caracteres", pero `@Size(max = 30)` permite 30. Unificar el mensaje en 30, como en `UsuarioEditDTO` y en la columna `VARCHAR(30)`.

## 5. Permitir que el cliente actualice su celular por `/api/usuarios/{id}` (no recomendado)

- La tarea pedia usar `PATCH /api/usuarios/{id}`, pero `SecurityConfig` lo restringe a `ADMINISTRADOR`. El checkout usa `PATCH /api/usuarios/me`, que recibe el mismo `UsuarioEditDTO` y toma el id del token.
- Abrir `/{id}` a clientes exigiria validar que el id coincida con el del token. No hace falta: `/me` ya cubre el caso de forma mas segura.
