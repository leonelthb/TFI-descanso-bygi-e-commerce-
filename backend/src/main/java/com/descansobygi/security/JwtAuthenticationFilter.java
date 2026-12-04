package com.descansobygi.security;

import com.descansobygi.repository.usuarios.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

// Filtro que se ejecuta una vez en cada request, antes de llegar al controller.
// Si la request trae un token válido, marca al usuario como autenticado.
// No se anota con @Component: se crea en SecurityConfig para que
// Spring Boot no lo registre dos veces.
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIJO_BEARER = "Bearer ";

    private final JwtTokenProvider jwtTokenProvider;

    private final UsuarioRepository usuarioRepository;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider, UsuarioRepository usuarioRepository) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // 1. Leer el header "Authorization: Bearer <token>".
        String token = extraerToken(request);

        // 2. Si hay token y es válido, cargar el usuario en el SecurityContext.
        if (token != null && jwtTokenProvider.validarToken(token)) {
            Long usuarioId = jwtTokenProvider.obtenerUsuarioId(token);
            // El rol vigente en la base prevalece sobre el del token emitido al iniciar sesión.
            usuarioRepository.findRolActivoPorId(usuarioId).ifPresent(rol -> {
                var permisos = List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
                var autenticacion = new UsernamePasswordAuthenticationToken(usuarioId, null, permisos);
                SecurityContextHolder.getContext().setAuthentication(autenticacion);
            });
        }

        // 4. Continuar con la cadena. Si no había token válido, el request sigue
        // sin autenticar y SecurityConfig decide si la ruta lo permite o devuelve 401.
        filterChain.doFilter(request, response);
    }

    private String extraerToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(PREFIJO_BEARER)) {
            return header.substring(PREFIJO_BEARER.length()).trim();
        }
        return null;
    }
}
