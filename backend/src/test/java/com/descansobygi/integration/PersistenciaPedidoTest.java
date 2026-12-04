package com.descansobygi.integration;

import com.descansobygi.dto.itemCarrito.ItemCarritoRequestDTO;
import com.descansobygi.dto.pedido.PedidoRequestDTO;
import com.descansobygi.enums.EstadoCarrito;
import com.descansobygi.enums.FormaDePago;
import com.descansobygi.enums.Rol;
import com.descansobygi.exception.BadRequestException;
import com.descansobygi.model.Carrito;
import com.descansobygi.model.Categoria;
import com.descansobygi.model.Marca;
import com.descansobygi.model.Producto;
import com.descansobygi.model.Usuario;
import com.descansobygi.repository.carrito.CarritoRepository;
import com.descansobygi.repository.carrito.ItemCarritoRepository;
import com.descansobygi.repository.catalogo.CategoriaRepository;
import com.descansobygi.repository.catalogo.MarcaRepository;
import com.descansobygi.repository.catalogo.ProductoRepository;
import com.descansobygi.repository.pedidos.PedidoRepository;
import com.descansobygi.repository.usuarios.UsuarioRepository;
import com.descansobygi.security.JwtTokenProvider;
import com.descansobygi.service.carrito.ICarritoService;
import com.descansobygi.service.pedidos.IPedidoService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PersistenciaPedidoTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtTokenProvider tokens;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private IPedidoService pedidoService;

    @Autowired
    private ICarritoService carritoService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CarritoRepository carritoRepository;

    @Autowired
    private ItemCarritoRepository itemCarritoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private MarcaRepository marcaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void confirmarPedidoGuardaPreciosDescuentaStockYCancelarLoReintegra() {
        Usuario usuario = crearUsuario();
        Producto producto = crearProducto(5);
        Carrito carrito = new Carrito();
        carrito.setEstado(EstadoCarrito.ACTIVO);
        carrito.setUsuario(usuario);
        carrito = carritoRepository.save(carrito);

        carritoService.agregarAlCarrito(usuario.getId(),
                new ItemCarritoRequestDTO(2, producto.getId()));
        // Simula requests HTTP separados: deja que la siguiente transacción recargue el carrito y sus items.
        entityManager.flush();
        entityManager.clear();
        var pedidoCreado = pedidoService.crearPedido(usuario.getId(),
                new PedidoRequestDTO(FormaDePago.TRANSFERENCIA));

        assertEquals(0, new BigDecimal("21.00").compareTo(pedidoCreado.total()));
        assertEquals(FormaDePago.TRANSFERENCIA, pedidoCreado.formaDePago());
        assertEquals(1, pedidoCreado.detalles().size());
        assertEquals(0, new BigDecimal("10.50").compareTo(pedidoCreado.detalles().getFirst().precioUnitario()));
        assertEquals(0, new BigDecimal("21.00").compareTo(pedidoCreado.detalles().getFirst().subtotal()));

        entityManager.flush();
        entityManager.clear();

        assertEquals(3, productoRepository.findById(producto.getId()).orElseThrow().getStock());
        assertTrue(itemCarritoRepository.findByCarritoIdAndEliminadoFalse(carrito.getId()).isEmpty());
        assertFalse(pedidoRepository.findById(pedidoCreado.id()).orElseThrow().isEliminado());

        var pedidoCancelado = pedidoService.cancelarPedido(pedidoCreado.id());
        entityManager.flush();
        entityManager.clear();

        assertTrue(pedidoCancelado.cancelado());
        assertEquals(5, productoRepository.findById(producto.getId()).orElseThrow().getStock());
        assertTrue(pedidoRepository.findById(pedidoCreado.id()).orElseThrow().isEliminado());
    }

    @Test
    void noConfirmaPedidoSiElStockCambioDesdeQueSeAgregoElItem() {
        Usuario usuario = crearUsuario();
        Producto producto = crearProducto(1);
        Carrito carrito = new Carrito();
        carrito.setEstado(EstadoCarrito.ACTIVO);
        carrito.setUsuario(usuario);
        carrito = carritoRepository.save(carrito);
        carritoService.agregarAlCarrito(usuario.getId(),
                new ItemCarritoRequestDTO(1, producto.getId()));

        producto.setStock(0);
        productoRepository.save(producto);
        entityManager.flush();
        entityManager.clear();

        assertThrows(BadRequestException.class, () -> pedidoService.crearPedido(
                usuario.getId(), new PedidoRequestDTO(FormaDePago.EFECTIVO)));
    }

    @Test
    void unClienteNoPuedeListarTodosLosPedidos() throws Exception {
        Usuario cliente = crearUsuario();
        mvc.perform(get("/api/pedidos")
                        .header("Authorization", "Bearer " + tokens.generarToken(cliente)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unPedidoPropioEsVisibleYElMismoPedidoDevuelve404ParaOtroCliente() throws Exception {
        Usuario titular = crearUsuario();
        Usuario otroCliente = crearUsuario();
        Producto producto = crearProducto(3);
        Carrito carrito = new Carrito();
        carrito.setEstado(EstadoCarrito.ACTIVO);
        carrito.setUsuario(titular);
        carritoRepository.save(carrito);
        carritoService.agregarAlCarrito(titular.getId(), new ItemCarritoRequestDTO(1, producto.getId()));
        entityManager.flush();
        entityManager.clear();
        var pedido = pedidoService.crearPedido(titular.getId(), new PedidoRequestDTO(FormaDePago.EFECTIVO));
        entityManager.flush();
        entityManager.clear();

        mvc.perform(get("/api/pedidos/{id}", pedido.id())
                        .header("Authorization", "Bearer " + tokens.generarToken(titular)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/pedidos/{id}", pedido.id())
                        .header("Authorization", "Bearer " + tokens.generarToken(otroCliente)))
                .andExpect(status().isNotFound());
    }

    @Test
    void noConfirmaPedidoSiElUsuarioNoTieneCelularValido() {
        Usuario usuario = crearUsuario();
        usuario.setCelular("11 2345 6789");
        usuarioRepository.save(usuario);
        Producto producto = crearProducto(2);
        Carrito carrito = new Carrito();
        carrito.setEstado(EstadoCarrito.ACTIVO);
        carrito.setUsuario(usuario);
        carritoRepository.save(carrito);
        carritoService.agregarAlCarrito(usuario.getId(), new ItemCarritoRequestDTO(1, producto.getId()));
        entityManager.flush();
        entityManager.clear();

        assertThrows(BadRequestException.class, () -> pedidoService.crearPedido(
                usuario.getId(), new PedidoRequestDTO(FormaDePago.TRANSFERENCIA)));
    }

    @Test
    void unPedidoPagadoNoSePuedeCancelar() {
        Usuario usuario = crearUsuario();
        Producto producto = crearProducto(2);
        Carrito carrito = new Carrito();
        carrito.setEstado(EstadoCarrito.ACTIVO);
        carrito.setUsuario(usuario);
        carritoRepository.save(carrito);
        carritoService.agregarAlCarrito(usuario.getId(), new ItemCarritoRequestDTO(1, producto.getId()));
        entityManager.flush();
        entityManager.clear();
        var pedido = pedidoService.crearPedido(usuario.getId(), new PedidoRequestDTO(FormaDePago.TRANSFERENCIA));
        assertFalse(pedido.pagado());

        var pagado = pedidoService.marcarComoPagado(pedido.id());
        entityManager.flush();
        entityManager.clear();

        assertTrue(pagado.pagado());
        assertTrue(pedidoRepository.findById(pedido.id()).orElseThrow().isPagado());
        assertThrows(BadRequestException.class, () -> pedidoService.cancelarPedido(pedido.id()));
        assertFalse(pedidoRepository.findById(pedido.id()).orElseThrow().isEliminado());
    }

    @Test
    void unClienteNoPuedeMarcarUnPedidoComoPagado() throws Exception {
        Usuario cliente = crearUsuario();
        mvc.perform(patch("/api/pedidos/{id}/pagado", 1)
                        .header("Authorization", "Bearer " + tokens.generarToken(cliente)))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginConContrasenaIncorrectaDevuelve401() throws Exception {
        Usuario cliente = crearUsuario();
        cliente.setContrasena(passwordEncoder.encode("clave-valida"));
        usuarioRepository.saveAndFlush(cliente);

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mail":"%s","contrasena":"incorrecta"}
                                """.formatted(cliente.getMail())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registroRechazaCelularInvalidoYContrasenaCorta() throws Exception {
        String base = """
                {"nombre":"Cliente","apellido":"Prueba","mail":"registro-valido@example.com","contrasena":"%s","celular":"%s"}
                """;
        for (String payload : new String[]{
                base.formatted("abc123", "+543541607055"),
                base.formatted("clave-valida", "3541 607055"),
                base.formatted("á".repeat(37), "+543541607055")}) {
            mvc.perform(post("/api/usuarios/registrar")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/usuarios/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(base.formatted("contraseña-de-prueba-larga", "+543541607055")))
                .andExpect(status().isCreated());
    }

    @Test
    void perfilYAdministracionRechazanCelularNoNormalizado() throws Exception {
        Usuario cliente = crearUsuario();
        Usuario admin = crearUsuario();
        admin.setRol(Rol.ADMINISTRADOR);
        usuarioRepository.saveAndFlush(admin);
        String invalido = """
                {"celular":"3541 607055"}
                """;
        mvc.perform(patch("/api/usuarios/me")
                        .header("Authorization", "Bearer " + tokens.generarToken(cliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalido))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/usuarios/{id}", cliente.getId())
                        .header("Authorization", "Bearer " + tokens.generarToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalido))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/usuarios/me")
                        .header("Authorization", "Bearer " + tokens.generarToken(cliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"celular":""}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void unTokenPrevioRespetaElRolActualYLaBajaDeLaCuenta() throws Exception {
        Usuario usuario = crearUsuario();
        usuario.setRol(Rol.ADMINISTRADOR);
        usuarioRepository.saveAndFlush(usuario);
        String bearer = "Bearer " + tokens.generarToken(usuario);

        mvc.perform(get("/api/pedidos").header("Authorization", bearer))
                .andExpect(status().isOk());
        usuario.setRol(Rol.USUARIO);
        usuarioRepository.saveAndFlush(usuario);
        mvc.perform(get("/api/pedidos").header("Authorization", bearer))
                .andExpect(status().isForbidden());

        usuario.setEliminado(true);
        usuarioRepository.saveAndFlush(usuario);
        mvc.perform(get("/api/usuarios/me").header("Authorization", bearer))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void dosConfirmacionesDelMismoCarritoGeneranUnSoloPedido() throws Exception {
        var datos = prepararCarritoConcurrente();
        try {
            Runnable confirmar = () -> pedidoService.crearPedido(
                    datos.usuario(), new PedidoRequestDTO(FormaDePago.TRANSFERENCIA));
            assertEquals(1, ejecutarEnParalelo(confirmar, confirmar));
            assertEquals(1, pedidoRepository.findByUsuarioIdAndEliminadoFalseOrderByFechaAltaDesc(datos.usuario()).size());
            assertEquals(4, productoRepository.findById(datos.producto()).orElseThrow().getStock());
        } finally {
            limpiarCarritoConcurrente(datos);
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void pagoYCancelacionSimultaneosDejanUnSoloEstado() throws Exception {
        var datos = prepararCarritoConcurrente();
        try {
            Long id = pedidoService.crearPedido(
                    datos.usuario(), new PedidoRequestDTO(FormaDePago.TRANSFERENCIA)).id();
            assertEquals(1, ejecutarEnParalelo(
                    () -> pedidoService.marcarComoPagado(id),
                    () -> pedidoService.cancelarPedido(id)));

            var pedido = pedidoRepository.findById(id).orElseThrow();
            assertTrue(pedido.isPagado() ^ pedido.isEliminado());
            assertEquals(pedido.isPagado() ? 4 : 5,
                    productoRepository.findById(datos.producto()).orElseThrow().getStock());
        } finally {
            limpiarCarritoConcurrente(datos);
        }
    }

    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private JdbcTemplate jdbc;

    private record CarritoConcurrente(Long usuario, Long carrito, Long producto, Long categoria, Long marca) {}

    private CarritoConcurrente prepararCarritoConcurrente() {
        return new TransactionTemplate(transactionManager).execute(status -> {
            Usuario usuario = crearUsuario();
            Producto producto = crearProducto(5);
            Carrito carrito = new Carrito();
            carrito.setEstado(EstadoCarrito.ACTIVO);
            carrito.setUsuario(usuario);
            carrito = carritoRepository.save(carrito);
            carritoService.agregarAlCarrito(usuario.getId(), new ItemCarritoRequestDTO(1, producto.getId()));
            return new CarritoConcurrente(usuario.getId(), carrito.getId(), producto.getId(),
                    producto.getCategoria().getId(), producto.getMarca().getId());
        });
    }

    private void limpiarCarritoConcurrente(CarritoConcurrente datos) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            jdbc.update("DELETE FROM detalles_pedido WHERE pedido_id IN (SELECT id FROM pedidos WHERE usuario_id = ?)", datos.usuario());
            jdbc.update("DELETE FROM pedidos WHERE usuario_id = ?", datos.usuario());
            jdbc.update("DELETE FROM items_carrito WHERE carrito_id = ?", datos.carrito());
            jdbc.update("DELETE FROM carritos WHERE id = ?", datos.carrito());
            jdbc.update("DELETE FROM usuarios WHERE id = ?", datos.usuario());
            jdbc.update("DELETE FROM productos WHERE id = ?", datos.producto());
            jdbc.update("DELETE FROM categorias WHERE id = ?", datos.categoria());
            jdbc.update("DELETE FROM marcas WHERE id = ?", datos.marca());
        });
    }

    private int ejecutarEnParalelo(Runnable primera, Runnable segunda) throws Exception {
        var inicio = new CyclicBarrier(2);
        try (var hilos = Executors.newFixedThreadPool(2)) {
            var uno = hilos.submit(() -> ejecutarDesdeBarrera(inicio, primera));
            var dos = hilos.submit(() -> ejecutarDesdeBarrera(inicio, segunda));
            return uno.get(15, TimeUnit.SECONDS) + dos.get(15, TimeUnit.SECONDS);
        }
    }

    private int ejecutarDesdeBarrera(CyclicBarrier inicio, Runnable accion) throws Exception {
        inicio.await(5, TimeUnit.SECONDS);
        try {
            accion.run();
            return 1;
        } catch (BadRequestException esperada) {
            return 0;
        }
    }

    private Usuario crearUsuario() {
        Usuario usuario = new Usuario();
        usuario.setNombre("Usuario de prueba");
        usuario.setApellido("Integración");
        usuario.setMail("pedido-" + UUID.randomUUID() + "@ejemplo.com");
        usuario.setContrasena("no-utilizable-en-login");
        // Celular válido: confirmar un pedido lo exige (RN30).
        usuario.setCelular("+543541607055");
        usuario.setRol(Rol.USUARIO);
        return usuarioRepository.save(usuario);
    }

    private Producto crearProducto(int stock) {
        String identificador = UUID.randomUUID().toString();
        Categoria categoria = new Categoria();
        categoria.setNombre("Categoría de pedido " + identificador);
        categoria = categoriaRepository.save(categoria);

        Marca marca = new Marca();
        marca.setNombre("Marca de pedido " + identificador);
        marca = marcaRepository.save(marca);

        Producto producto = new Producto();
        producto.setNombre("Producto de pedido " + identificador);
        producto.setDescripcion("Producto de prueba transaccional");
        producto.setPrecio(new BigDecimal("10.50"));
        producto.setStock(stock);
        producto.setMarca(marca);
        producto.setCategoria(categoria);
        return productoRepository.save(producto);
    }
}
