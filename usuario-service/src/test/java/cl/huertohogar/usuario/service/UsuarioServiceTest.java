package cl.huertohogar.usuario.service;

import cl.huertohogar.usuario.dto.AuthResponse;
import cl.huertohogar.usuario.dto.LoginRequest;
import cl.huertohogar.usuario.dto.RegisterRequest;
import cl.huertohogar.usuario.model.Usuario;
import cl.huertohogar.usuario.repository.UsuarioRepository;
import cl.huertohogar.usuario.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository repo;

    @Mock
    private PasswordEncoder encoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private UsuarioService service;

    private Usuario cliente;

    @BeforeEach
    void setUp() {
        cliente = new Usuario();
        cliente.setId(2L);
        cliente.setName("Juan Perez");
        cliente.setEmail("cliente@correo.com");
        cliente.setPassword("hash-clave");
        cliente.setRole("user");
        cliente.setPuntos(250);
    }

    @Test
    void registrarAsignaRolUserY50Puntos() {
        RegisterRequest req = new RegisterRequest("Maria", "Maria@Correo.cl", "clave123");
        when(repo.existsByEmail("maria@correo.cl")).thenReturn(false);
        when(encoder.encode("clave123")).thenReturn("encoded");
        when(repo.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario guardado = service.registrar(req);

        assertEquals("maria@correo.cl", guardado.getEmail());
        assertEquals("user", guardado.getRole());
        assertEquals(50, guardado.getPuntos());
    }

    @Test
    void registrarCorreoDuplicadoLanzaConflict() {
        RegisterRequest req = new RegisterRequest("Juan", "cliente@correo.com", "clave123");
        when(repo.existsByEmail("cliente@correo.com")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.registrar(req));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(repo, never()).save(any());
    }

    @Test
    void loginValidoDevuelveJwtYDatos() {
        when(repo.findByEmail("cliente@correo.com")).thenReturn(Optional.of(cliente));
        when(encoder.matches("cliente123", "hash-clave")).thenReturn(true);
        when(jwtService.issue("cliente@correo.com", "user")).thenReturn("jwt-token-demo");

        AuthResponse response = service.login(new LoginRequest("cliente@correo.com", "cliente123"));

        assertEquals("jwt-token-demo", response.token());
        assertEquals("user", response.role());
        assertEquals(250, response.puntos());
    }

    @Test
    void renovarTokenEmiteNuevoJwt() {
        when(repo.findByEmail("cliente@correo.com")).thenReturn(Optional.of(cliente));
        when(jwtService.issue("cliente@correo.com", "user")).thenReturn("jwt-renovado");

        AuthResponse response = service.renovarToken("cliente@correo.com");

        assertEquals("jwt-renovado", response.token());
        assertEquals(2L, response.id());
    }
}
