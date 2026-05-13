package com.dev.kuntur.model;

public class Notificacion {
    private String titulo;
    private String mensaje;
    private String tipo; // ej: "RESERVA", "MENSAJE", "SISTEMA"
    private String url;   // URL a la que redirigir al hacer clic

    public Notificacion() {
    }

    public Notificacion(String titulo, String mensaje, String tipo, String url) {
        this.titulo = titulo;
        this.mensaje = mensaje;
        this.tipo = tipo;
        this.url = url;
    }

    public static NotificacionBuilder builder() {
        return new NotificacionBuilder();
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public static class NotificacionBuilder {
        private String titulo;
        private String mensaje;
        private String tipo;
        private String url;

        public NotificacionBuilder titulo(String titulo) {
            this.titulo = titulo;
            return this;
        }

        public NotificacionBuilder mensaje(String mensaje) {
            this.mensaje = mensaje;
            return this;
        }

        public NotificacionBuilder tipo(String tipo) {
            this.tipo = tipo;
            return this;
        }

        public NotificacionBuilder url(String url) {
            this.url = url;
            return this;
        }

        public Notificacion build() {
            return new Notificacion(titulo, mensaje, tipo, url);
        }
    }
}
