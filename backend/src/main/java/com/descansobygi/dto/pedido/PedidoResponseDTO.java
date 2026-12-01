package com.descansobygi.dto.pedido;

import com.descansobygi.enums.FormaDePago;
import com.descansobygi.dto.detallePedido.DetallePedidoResponseDTO;
import com.descansobygi.model.Pedido;
import com.descansobygi.model.Usuario;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

// Devuelve el resumen y las líneas históricas del pedido, incluyendo el precio guardado al comprar.
// Los datos de contacto del cliente permiten al administrador coordinar el pago por WhatsApp,
// incluso si el usuario fue dado de baja. El cliente solo recibe sus propios pedidos.

public record PedidoResponseDTO(
        Long id,
        BigDecimal total,
        FormaDePago formaDePago,
        Long usuarioId,
        LocalDateTime fechaAlta,
        boolean cancelado,
        List<DetallePedidoResponseDTO> detalles,
        boolean pagado,
        String usuarioNombre,
        String usuarioApellido,
        String usuarioMail,
        String usuarioCelular
) {

    public static PedidoResponseDTO fromEntidad(Pedido pedido) {
        Usuario usuario = pedido.getUsuario();
        return new PedidoResponseDTO(
                pedido.getId(),
                pedido.getTotal(),
                pedido.getFormaDePago(),
                usuario.getId(),
                pedido.getFechaAlta(),
                pedido.isEliminado(),
                pedido.getDetalles().stream()
                        .filter(detalle -> !detalle.isEliminado())
                        .map(DetallePedidoResponseDTO::fromEntidad)
                        .toList(),
                pedido.isPagado(),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getMail(),
                usuario.getCelular()
        );
    }
}
