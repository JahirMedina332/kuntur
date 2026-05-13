package com.dev.kuntur.DTO;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegistroRequest {
	 @NotBlank(message = "El nombre es obligatorio")
	    private String nombre;
	    
	    @NotBlank(message = "El email es obligatorio")
	    @Email(message = "Debe ser un email válido")
	    private String email;
	    
	    @NotBlank(message = "La contraseña es obligatoria")
	    @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
	    private String password;
	    
	    @NotBlank(message = "Debe confirmar la contraseña")
	    private String confirmPassword;
	    
	    @NotBlank(message = "El teléfono es obligatorio")
	    private String telefono;
	    
	    @NotBlank(message = "La dirección es obligatoria")
	    private String direccion;
	    
	    private String descripcion;
	    
	    @NotBlank(message = "Debe seleccionar un tipo de usuario")
	    private String rol;

    // Getters and Setters
    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }
}
