package com.teqmed.teqruta.security;

import com.teqmed.teqruta.model.UsuarioEntity;
import com.teqmed.teqruta.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_USUARIO = "usuarioAutenticado";

    private final TokenService tokenService;
    private final UsuarioRepository usuarioRepository;

    public AuthInterceptor(TokenService tokenService, UsuarioRepository usuarioRepository) {
        this.tokenService = tokenService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // Si el cliente movil envia cabecera de firma HMAC de API, se valida integridad
        String firmaHeader = request.getHeader("X-TeqRuta-Signature");
        if (firmaHeader != null && !firmaHeader.isBlank()) {
            String timestamp = request.getHeader("X-TeqRuta-Timestamp");
            boolean firmaValida = tokenService.verificarFirmaPeticion(
                    request.getMethod(),
                    request.getRequestURI(),
                    timestamp,
                    firmaHeader
            );
            if (!firmaValida) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Firma digital de la peticion API invalida o expirada.");
            }
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debe iniciar sesion para acceder a este recurso.");
        }

        String token = authHeader.substring(7).trim();
        UsuarioAutenticado tokenUser = tokenService.validarToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesion invalida o expirada. Vuelva a ingresar."));

        Optional<UsuarioEntity> enBd = usuarioRepository.findById(tokenUser.id());
        if (enBd.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La cuenta de usuario ya no existe en el sistema.");
        }

        UsuarioEntity actual = enBd.get();
        request.setAttribute(ATTR_USUARIO, new UsuarioAutenticado(
                actual.getId(),
                actual.getCorreo(),
                actual.getNombre(),
                actual.getRol()
        ));
        return true;
    }
}
