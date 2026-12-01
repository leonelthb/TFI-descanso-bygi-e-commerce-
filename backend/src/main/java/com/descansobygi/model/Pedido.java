
package com.descansobygi.model;

import com.descansobygi.enums.FormaDePago;
import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

// Representa un pedido realizado por un usuario.
@Entity
@Table(name = "pedidos", indexes = {
        @Index(name = "idx_pedidos_usuario", columnList = "usuario_id")
})
@Check(constraints = "total >= 0")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Pedido extends Base {

    // Importe total del pedido.
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    // Forma de pago seleccionada para el pedido.
    @Enumerated(EnumType.STRING)
    @Column(name = "forma_de_pago", nullable = false, length = 20)
    private FormaDePago formaDePago;

    // Un usuario puede realizar múltiples pedidos.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    // Lo marca el administrador después de coordinar el pago por WhatsApp. Un pedido pagado no se puede cancelar.
    // El valor por defecto permite agregar la columna en tablas que ya tienen pedidos.
    @Column(nullable = false)
    @ColumnDefault("false")
    private boolean pagado = false;

    @OneToMany(mappedBy = "pedido", fetch = FetchType.LAZY)
    private Set<DetallePedido> detalles = new HashSet<>();

    public void calcularTotal() {
        this.total = this.detalles.stream()
                .map(DetallePedido::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
