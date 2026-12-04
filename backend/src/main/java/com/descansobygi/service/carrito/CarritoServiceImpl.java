package com.descansobygi.service.carrito;

import com.descansobygi.dto.carrito.CarritoResponseDTO;
import com.descansobygi.dto.itemCarrito.ItemCarritoRequestDTO;
import com.descansobygi.dto.itemCarrito.ItemCarritoResponseDTO;
import com.descansobygi.enums.EstadoCarrito;
import com.descansobygi.exception.BadRequestException;
import com.descansobygi.exception.ResourceNotFoundException;
import com.descansobygi.model.Carrito;
import com.descansobygi.model.ItemCarrito;
import com.descansobygi.model.Producto;
import com.descansobygi.repository.carrito.CarritoRepository;
import com.descansobygi.repository.carrito.ItemCarritoRepository;
import com.descansobygi.repository.catalogo.ProductoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
@Service
public class CarritoServiceImpl  implements ICarritoService{

    @Autowired
    private CarritoRepository carritoRepository;

    @Autowired
    private ItemCarritoRepository itemCarritoRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Transactional(readOnly = true)
    @Override
    public CarritoResponseDTO obtenerCarritoActivo(Long usuarioId) {
        Carrito carrito = obtenerCarritoActivoOThrow(usuarioId);
        return CarritoResponseDTO.fromEntidad(carrito);
    }

    @Transactional
    @Override
    public ItemCarritoResponseDTO agregarAlCarrito(Long usuarioId, ItemCarritoRequestDTO dto) {
        Carrito carrito = bloquearCarritoActivo(usuarioId);

        Producto producto = productoRepository.findById(dto.productoId())
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));

        if (producto.isEliminado()) {
            throw new ResourceNotFoundException("Producto no encontrado");
        }

        ItemCarrito item = itemCarritoRepository
                .findByCarritoIdAndProductoIdAndEliminadoFalse(carrito.getId(), producto.getId())
                .orElseGet(() -> dto.toEntidad(carrito, producto));
        int cantidadAcumulada = item.getId() == null
                ? dto.cantidad()
                : item.getCantidad() + dto.cantidad();

        if (producto.getStock() < cantidadAcumulada) {
            throw new BadRequestException("Stock insuficiente");
        }

        item.setCantidad(cantidadAcumulada);
        item.setSubtotal(producto.getPrecio().multiply(new BigDecimal(cantidadAcumulada)));
        return ItemCarritoResponseDTO.fromEntidad(itemCarritoRepository.save(item));
    }

    @Transactional
    @Override
    public ItemCarritoResponseDTO modificarCantidad(Long usuarioId, Long itemId, Integer nuevaCantidad) {
        ItemCarrito item = obtenerItemDelUsuarioOThrow(usuarioId, itemId);

        if (nuevaCantidad <= 0) {
            throw new BadRequestException("La cantidad debe ser mayor a 0");
        }

        if (item.getProducto().isEliminado()) {
            throw new ResourceNotFoundException("Producto no encontrado");
        }
        if (item.getProducto().getStock() < nuevaCantidad) {
            throw new BadRequestException("Stock insuficiente");
        }

        item.setCantidad(nuevaCantidad);
        item.setSubtotal(item.getProducto().getPrecio().multiply(new BigDecimal(nuevaCantidad)));

        return ItemCarritoResponseDTO.fromEntidad(itemCarritoRepository.save(item));
    }

    @Transactional
    @Override
    public void eliminarDelCarrito(Long usuarioId, Long itemId) {
        ItemCarrito item = obtenerItemDelUsuarioOThrow(usuarioId, itemId);
        item.setEliminado(true);
        itemCarritoRepository.save(item);
    }

    @Transactional
    @Override
    public void vaciarCarrito(Long usuarioId) {
        Carrito carrito = bloquearCarritoActivo(usuarioId);
        var items = itemCarritoRepository.findByCarritoIdAndEliminadoFalse(carrito.getId());
        items.forEach(item -> item.setEliminado(true));
        itemCarritoRepository.saveAll(items);
    }

    // --- Métodos privados ---

    private Carrito obtenerCarritoActivoOThrow(Long usuarioId) {
        return carritoRepository.findByUsuarioIdAndEstadoAndEliminadoFalse(usuarioId, EstadoCarrito.ACTIVO)
                .orElseThrow(() -> new ResourceNotFoundException("Carrito activo no encontrado"));
    }

    private Carrito bloquearCarritoActivo(Long usuarioId) {
        return carritoRepository.findActivoParaActualizar(usuarioId, EstadoCarrito.ACTIVO)
                .orElseThrow(() -> new ResourceNotFoundException("Carrito activo no encontrado"));
    }

    private ItemCarrito obtenerItemDelUsuarioOThrow(Long usuarioId, Long itemId) {
        Carrito carrito = bloquearCarritoActivo(usuarioId);
        ItemCarrito item = itemCarritoRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item no encontrado"));

        // Verifica que el item pertenezca al carrito activo del usuario
        if (!item.getCarrito().getId().equals(carrito.getId()) || item.isEliminado()) {
            throw new ResourceNotFoundException("Item no encontrado");
        }
        return item;
    }
}
