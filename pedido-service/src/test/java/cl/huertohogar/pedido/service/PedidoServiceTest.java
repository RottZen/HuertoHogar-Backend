package cl.huertohogar.pedido.service;

import cl.huertohogar.pedido.client.ProductoClient;
import cl.huertohogar.pedido.client.UsuarioClient;
import cl.huertohogar.pedido.dto.CrearPedidoRequest;
import cl.huertohogar.pedido.dto.ItemRequest;
import cl.huertohogar.pedido.dto.PedidoResponse;
import cl.huertohogar.pedido.dto.ProductoDto;
import cl.huertohogar.pedido.model.Pedido;
import cl.huertohogar.pedido.repository.PedidoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository repo;

    @Mock
    private ProductoClient productoClient;

    @Mock
    private UsuarioClient usuarioClient;

    @InjectMocks
    private PedidoService service;

    @Test
    void crearPedidoCalculaTotalDescuentaStockYSumaPuntos() {
        CrearPedidoRequest req = new CrearPedidoRequest(2L, List.of(new ItemRequest(1L, 3)));
        ProductoDto manzana = new ProductoDto(1L, "FR001", "Manzana Fuji", 1200, 10);

        when(productoClient.obtener(1L)).thenReturn(manzana);
        when(repo.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            if (p.getId() == null) {
                p.setId(5L);
            }
            return p;
        });

        PedidoResponse response = service.crear(req, "Bearer token");

        assertEquals("HH-1005", response.codigo());
        assertEquals(3600, response.total());
        assertEquals(360, response.puntosGanados());
        verify(productoClient).ajustarStock(1L, -3, "Bearer token");
        verify(usuarioClient).sumarPuntos(2L, 360, "Bearer token");
    }

    @Test
    void crearPedidoConStockInsuficienteLanzaConflict() {
        CrearPedidoRequest req = new CrearPedidoRequest(2L, List.of(new ItemRequest(1L, 25)));
        ProductoDto manzana = new ProductoDto(1L, "FR001", "Manzana Fuji", 1200, 10);

        when(productoClient.obtener(1L)).thenReturn(manzana);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(req, "Bearer token"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(repo, never()).save(any());
    }

    @Test
    void cambiarEstadoActualizaPedidoExistente() {
        Pedido pedido = new Pedido();
        pedido.setId(1L);
        pedido.setCodigo("HH-1001");
        pedido.setUsuarioId(2L);
        pedido.setEstado(0);
        pedido.setTotal(5000);

        when(repo.findByCodigo("HH-1001")).thenReturn(Optional.of(pedido));
        when(repo.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        PedidoResponse actualizado = service.cambiarEstado("hh-1001", 2);

        assertEquals(2, actualizado.estado());
    }
}
