package com.teqmed.teqruta.dto;

import com.teqmed.teqruta.model.RolUsuario;
import com.teqmed.teqruta.model.UsuarioEntity;

public class AuthDtos {

    public record LoginRequest(String correo, String clave) {}

    public record RegistroRequest(String nombre, String correo, String clave, RolUsuario rol) {}

    public record RecuperarClaveRequest(String correo, String nombreVerificacion, String nuevaClave) {}

    public record ActualizarPerfilRequest(String nombre, String claveActual, String nuevaClave) {}

    public record UsuarioDto(String id, String nombre, String correo, RolUsuario rol) {
        public static UsuarioDto fromEntity(UsuarioEntity entity) {
            return new UsuarioDto(entity.getId(), entity.getNombre(), entity.getCorreo(), entity.getRol());
        }
    }

    public record AuthResponse(String token, UsuarioDto usuario) {}
}
