package cl.huertohogar.pedido.controller;

import cl.huertohogar.pedido.dto.CrearPedidoRequest;
import cl.huertohogar.pedido.dto.EstadoRequest;
import cl.huertohogar.pedido.dto.PedidoResponse;
import cl.huertohogar.pedido.service.PedidoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoController {

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    // Confirmar pedido (Carrito.jsx)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PedidoResponse crear(@Valid @RequestBody CrearPedidoRequest req, @RequestHeader(value = "Authorization", required = false) String authHeader) {
        return service.crear(req, authHeader);
    }

    // Seguimiento (Seguimiento.jsx): GET /api/v1/pedidos/HH-1001
    @GetMapping("/{codigo}")
    public PedidoResponse obtener(@PathVariable String codigo) {
        return service.obtenerPorCodigo(codigo);
    }

    // Historial de compras (Perfil.jsx): GET /api/v1/pedidos?usuarioId=2
    @GetMapping
    public List<PedidoResponse> historial(@RequestParam(required = false) Long usuarioId,
                                          Authentication auth,
                                          @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (usuarioId == null && !tieneRolGestion(auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo administradores o vendedores pueden listar todas las ordenes");
        }
        if (usuarioId != null && !tieneRolGestion(auth)) {
            service.validarPropietarioHistorial(usuarioId, authHeader);
        }
        return service.historial(usuarioId);
    }

    // Cambiar estado (para el administrador)
    @PutMapping("/{codigo}/estado")
    public PedidoResponse cambiarEstado(@PathVariable String codigo, @Valid @RequestBody EstadoRequest req) {
        return service.cambiarEstado(codigo, req.estado());
    }

    private boolean tieneRolGestion(Authentication auth) {
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_VENDEDOR"));
    }
}
