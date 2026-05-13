# Kuntur - Marketplace de Servicios Professionals

Kuntur es una plataforma digital moderna diseñada para conectar proveedores de servicios con clientes de manera eficiente. El sistema integra Inteligencia Artificial para ofrecer una experiencia de usuario personalizada y facilitar la búsqueda de soluciones profesionales.

## 🚀 Inicio Rápido

### Requisitos Previos
- **Java:** JDK 21
- **Base de Datos:** PostgreSQL 15+
- **Maven:** 3.9+ (o usar el wrapper `./mvnw`)

### Configuración de la Base de Datos
1. Crea una base de datos llamada `kunturdb` en PostgreSQL.
2. Actualiza las credenciales en `src/main/resources/application.properties` si es necesario.

### Ejecución
```bash
./mvnw spring-boot:run
```
La aplicación estará disponible en `http://localhost:8080`.

## 🛠️ Tecnologías Principales
- **Backend:** Spring Boot 3.5.0, Spring Data JPA, Spring Security.
- **IA:** Spring AI con Groq (Llama 3.3).
- **Frontend:** Thymeleaf, CSS3, JavaScript Vanilla.
- **Comunicación:** WebSockets para chat en tiempo real.

## 📂 Estructura del Proyecto
- `src/main/java`: Lógica de negocio, modelos y controladores.
- `src/main/resources/templates`: Vistas del sistema.
- `src/main/resources/static`: Archivos CSS, JS e imágenes.

## 📄 Documentación Adicional
- [PRD.md](./PRD.md): Documento de Requerimientos del Producto.
- [GEMINI.md](./GEMINI.md): Instrucciones técnicas y contexto para el asistente IA.

---
Desarrollado por **EagleDev 2025**
