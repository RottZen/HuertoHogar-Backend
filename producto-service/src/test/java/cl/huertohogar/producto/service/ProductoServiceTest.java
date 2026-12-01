package cl.huertohogar.producto.service;

import cl.huertohogar.producto.model.Producto;
import cl.huertohogar.producto.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository repo;

    @InjectMocks
    private ProductoService service;

    private Producto manzana;

    @BeforeEach
    void setUp() {
        manzana = new Producto();
        manzana.setId(1L);
        manzana.setCodigo("FR001");
        manzana.setName("Manzana Fuji");
        manzana.setCategoria("frutas");
        manzana.setPrice(1200);
        manzana.setStock(20);
        manzana.setUnidad("kg");
    }

    @Test
    void crearProductoExitoso() {
        when(repo.existsByCodigo("FR001")).thenReturn(false);
        when(repo.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        Producto creado = service.crear(manzana);

        assertEquals("FR001", creado.getCodigo());
        assertEquals("Manzana Fuji", creado.getName());
        verify(repo).save(any(Producto.class));
    }

    @Test
    void crearProductoConCodigoDuplicadoLanzaConflict() {
        when(repo.existsByCodigo("FR001")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(manzana));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(repo, never()).save(any());
    }

    @Test
    void ajustarStockDescuentaCorrectamente() {
        when(repo.findById(1L)).thenReturn(Optional.of(manzana));
        when(repo.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        Producto actualizado = service.ajustarStock(1L, -5);

        assertEquals(15, actualizado.getStock());
    }

    @Test
    void ajustarStockInsuficienteLanzaConflict() {
        when(repo.findById(1L)).thenReturn(Optional.of(manzana));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.ajustarStock(1L, -50));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(repo, never()).save(any());
    }
}
