package com.descansobygi.dto.usuarios;

import com.descansobygi.model.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record UsuarioEditDTO(

        @Pattern(regexp = ".*\\S.*", message = "El nombre no puede estar vacío")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,


        @Pattern(regexp = ".*\\S.*", message = "El apellido no puede estar vacío")
        @Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
        String apellido,


        @Email(message = "El correo electrónico no tiene un formato válido")
        @Size(max = 150, message = "El correo no puede superar los 150 caracteres")
        String mail,

        @Pattern(regexp = "^$|^\\+54[1-8]\\d{9,10}$", message = "El celular debe tener formato +54 seguido de 10 u 11 dígitos, sin 0 ni 9 inicial")
        String celular
) {
    // Copia los datos del DTO a la entidad existente (no toca contraseña ni rol)
    public void aplicarA(Usuario usuario) {
        usuario.setNombre(this.nombre());
        usuario.setApellido(this.apellido());
        usuario.setMail(this.mail());
        usuario.setCelular(this.celular());
    }
}
