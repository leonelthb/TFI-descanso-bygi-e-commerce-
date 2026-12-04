
package com.descansobygi.repository.pedidos;

import com.descansobygi.model.Pedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.util.List;
import java.util.Optional;

// Proporciona las operaciones CRUD basicas para los pedidos
public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByUsuarioIdAndEliminadoFalseOrderByFechaAltaDesc(Long usuarioId);
    List<Pedido> findByEliminadoFalseOrderByFechaAltaDesc();
    List<Pedido> findAllByOrderByFechaAltaDesc();
    Optional<Pedido> findByIdAndEliminadoFalse(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pedido p WHERE p.id = :id")
    Optional<Pedido> findPorIdParaActualizar(@Param("id") Long id);

}
