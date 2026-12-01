# Cambios pendientes en el backend — celular y coordinacion de pago

Estos cambios **no estan implementados**. Surgen de la tarea que agrego el celular obligatorio en el checkout y la coordinacion de pago por WhatsApp (enlace `wa.me`) en el panel de administracion. Hoy todo se resuelve en el frontend, sin cambios en Java. Ninguno de estos cambios requiere servicios pagos ni dependencias nuevas.

## 1. Rechazar pedidos de usuarios sin celular (RN30)

- **Donde:** `service/pedidos/PedidoServiceImpl.java`, metodo `crearPedido`.
- **Que:** antes de crear el pedido, si `usuario.getCelular()` es nulo o esta en blanco, lanzar `BadRequestException("Cargá un celular en tu perfil para confirmar el pedido")`.
- **Por que:** hoy la regla solo la aplica la interfaz web. Quien llame a `POST /api/pedidos` directamente (Swagger, Postman) puede crear pedidos sin celular.

## 2. Validar el formato del celular en los DTO

- **Donde:** `dto/usuarios/UsuarioRequestDTO.java` y `dto/usuarios/UsuarioEditDTO.java`, campo `celular`.
- **Que:** agregar un `@Pattern` equivalente a la validacion del checkout: solo digitos, espacios, guiones y un `+` inicial, entre 10 y 15 digitos. Por ejemplo, `^\+?(?:[\s-]*\d){10,15}[\s-]*$`, aceptando tambien vacio si el campo sigue siendo opcional en el registro.
- **Por que:** hoy se acepta cualquier texto de hasta 30 caracteres, y el panel de administracion no puede armar el enlace de WhatsApp con esos valores.

## 3. Corregir el mensaje de validacion del registro

- **Donde:** `dto/usuarios/UsuarioRequestDTO.java`, lineas 33-34.
- **Que:** el comentario y el mensaje dicen "20 caracteres", pero `@Size(max = 30)` permite 30. Unificar el mensaje en 30, como en `UsuarioEditDTO` y en la columna `VARCHAR(30)`.

## 4. Devolver los datos de contacto del cliente en el pedido (opcional)

- **Donde:** `dto/pedido/PedidoResponseDTO.java`.
- **Que:** agregar `usuarioNombre`, `usuarioApellido` y `usuarioCelular`, tomados de `pedido.getUsuario()`.
- **Por que:** hoy el panel cruza `usuarioId` con `GET /api/usuarios`. Ese listado solo trae usuarios activos, asi que en los pedidos de clientes dados de baja no se puede ver el celular. Ademas, obliga a descargar todos los usuarios para ver la lista de pedidos.
- **A tener en cuenta:** este DTO tambien lo recibe el cliente en sus propios pedidos. Ahi solo veria sus propios datos, pero conviene confirmarlo como decision de privacidad.

## 5. Guardar el celular normalizado (opcional)

- **Que:** al registrar o editar, guardar tambien (o en lugar del valor original) el numero en formato internacional solo con digitos, por ejemplo `5491123456789`.
- **Por que:** el panel no adivina el codigo de pais. Si el numero se guarda sin codigo de pais o con 0 inicial, el administrador tiene que corregirlo a mano en Gestion de usuarios.
