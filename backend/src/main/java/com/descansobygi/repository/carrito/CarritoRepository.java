
package com.descansobygi.repository.carrito;

import com.descansobygi.enums.EstadoCarrito;
import com.descansobygi.model.Carrito;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

// Proporciona operaciones CRUD para los carritos.
public interface CarritoRepository extends JpaRepository<Carrito, Long> {
    Optional<Carrito> findByUsuarioIdAndEstadoAndEliminadoFalse(Long usuarioId, EstadoCarrito estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Carrito c WHERE c.usuario.id = :usuarioId AND c.estado = :estado AND c.eliminado = false")
    Optional<Carrito> findActivoParaActualizar(@Param("usuarioId") Long usuarioId,
                                             @Param("estado") EstadoCarrito estado);
}
