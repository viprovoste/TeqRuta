package com.teqmed.teqruta.security;

import com.teqmed.teqruta.model.RolUsuario;

public record UsuarioAutenticado(
        String id,
        String correo,
        String nombre,
        RolUsuario rol
) {
    public boolean tieneAlgunRol(RolUsuario... rolesPermitidos) {
        for (RolUsuario permitido : rolesPermitidos) {
            if (this.rol == permitido) {
                return true;
            }
        }
        return false;
    }
}
