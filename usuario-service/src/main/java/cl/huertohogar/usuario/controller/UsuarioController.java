package cl.huertohogar.usuario.controller;

import cl.huertohogar.usuario.dto.PuntosRequest;
import cl.huertohogar.usuario.dto.UpdateProfileRequest;
import cl.huertohogar.usuario.dto.UsuarioResponse;
import cl.huertohogar.usuario.model.Usuario;
import cl.huertohogar.usuario.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public UsuarioResponse obtener(@PathVariable Long id, Authentication auth) {
        validarPropietarioOAdmin(id, auth);
        return UsuarioResponse.from(service.obtener(id));
    }

    @PutMapping("/{id}")
    public UsuarioResponse actualizarPerfil(@PathVariable Long id,
                                            @Valid @RequestBody UpdateProfileRequest req,
                                            Authentication auth) {
        validarPropietarioOAdmin(id, auth);
        return UsuarioResponse.from(service.actualizarPerfil(id, req));
    }

    // Lo llama pedido-service al confirmar una compra
    @PatchMapping("/{id}/puntos")
    public UsuarioResponse ajustarPuntos(@PathVariable Long id,
                                         @Valid @RequestBody PuntosRequest req,
                                         Authentication auth) {
        validarPropietarioOAdmin(id, auth);
        return UsuarioResponse.from(service.ajustarPuntos(id, req.delta()));
    }

    private void validarPropietarioOAdmin(Long id, Authentication auth) {
        if (auth == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticacion requerida");
        }
        boolean esAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (esAdmin) {
            return;
        }
        Usuario objetivo = service.obtener(id);
        if (!objetivo.getEmail().equalsIgnoreCase(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para acceder a este usuario");
        }
    }
}
