package com.descansobygi.dto.usuarios;

import com.descansobygi.enums.Rol;
import com.descansobygi.model.Usuario;
import jakarta.validation.constraints.*;


// dto para recibir los datos de un usuario
// al registrarlo o modificarlo
public record UsuarioRequestDTO (

    // el nombre es obligatorio y admite hasta 100 chars
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    String nombre,

    // El apellido es oblogatorio y adminte tambien hasta 100
    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
    String apellido,

    // El correo es oblogatorio para el registro, y debe tener formato valido y unico
    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo electronico no tiene un formato valido")
    @Size(max = 150, message = "El correo no puede superar los 150 caracteres")
    String mail,

    // La contraseña se cifra al registrar y nunca se incluye en la respuesta.
    @NotBlank(message = "La contrasena es obligatoria")
    @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
    String contrasena,

    // Celular opcional en el registro. Es obligatorio para confirmar un pedido (RN30).
    @Pattern(regexp = "^$|^\\+54[1-8]\\d{9,10}$", message = "El celular debe tener formato +54 seguido de 10 u 11 dígitos, sin 0 ni 9 inicial")
    String celular


) {


    public Usuario toEntidad() {
        Usuario usuario = new Usuario();
        usuario.setNombre(this.nombre());
        usuario.setApellido(this.apellido());
        usuario.setMail(this.mail());
        usuario.setContrasena(this.contrasena());
        usuario.setCelular(this.celular());
        usuario.setRol(Rol.USUARIO);
        return usuario;
    }
}



