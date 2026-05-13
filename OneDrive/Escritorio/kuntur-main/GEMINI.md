# Kuntur - Marketplace de Servicios

Kuntur es una plataforma integral para la gestión y contratación de servicios profesionales, diseñada para conectar expertos con clientes de manera eficiente y segura. El proyecto utiliza tecnologías modernas de Java y Spring Boot, integrando Inteligencia Artificial para mejorar la experiencia del usuario.

## 🚀 Tecnologías

- **Lenguaje:** Java 21
- **Framework:** Spring Boot 3.5.0
- **Persistencia:** Spring Data JPA + PostgreSQL
- **Seguridad:** Spring Security (Autenticación basada en formularios y roles)
- **Frontend:** Thymeleaf + HTML/CSS/JS (Vanilla)
- **IA:** Spring AI con integración de Groq (Llama 3.3 70B)
- **Comunicación:** Spring WebSocket (Chat en tiempo real)
- **Utilidades:** Lombok, MapStruct

## 📂 Estructura del Proyecto

- `com.dev.kuntur.model`: Entidades JPA (`Usuario`, `Servicio`, `Reserva`, `Calificacion`, `Categoria`, `Mensaje`).
- `com.dev.kuntur.controller`: Controladores Web y API.
- `com.dev.kuntur.service`: Lógica de negocio e interfaces.
- `com.dev.kuntur.config`: Configuraciones de Seguridad, WebSocket, IA y Datos iniciales.
- `src/main/resources/templates`: Vistas Thymeleaf.
- `src/main/resources/static`: Recursos estáticos (JS, CSS, Imágenes).

## 🛠️ Comandos Clave

- **Construir el proyecto:** `./mvnw clean install`
- **Ejecutar la aplicación:** `./mvnw spring-boot:run`
- **Ejecutar pruebas:** `./mvnw test`

---

# Product Requirements Document (PRD) - Kuntur

## 1. Introducción
Kuntur es un marketplace de servicios que busca digitalizar la conexión entre proveedores locales y clientes. La plataforma permite a los profesionales publicar sus habilidades y a los usuarios encontrar y reservar soluciones a sus necesidades.

## 2. Roles de Usuario
- **CLIENTE:** Puede buscar servicios, chatear con proveedores, realizar reservas y calificar el trabajo recibido.
- **PROVEEDOR:** Puede crear y gestionar servicios, recibir reservas, gestionar su perfil profesional y responder mensajes.
- **ADMIN:** Gestión global de la plataforma, categorías y usuarios.

## 3. Requerimientos Funcionales

### 3.1 Gestión de Usuarios
- Registro e inicio de sesión seguro.
- Perfiles personalizables con fotos y descripciones (almacenamiento local de imágenes).
- Diferenciación de dashboards según el rol.

### 3.2 Catálogo de Servicios
- Los proveedores pueden crear servicios con título, descripción, precio y categoría.
- Búsqueda y filtrado de servicios por categoría.
- Visualización de detalles del servicio y del proveedor.

### 3.3 Sistema de Reservas
- Flujo de reserva: Pendiente -> Confirmada -> Completada/Cancelada.
- Historial de reservas para ambos roles.

### 3.4 Comunicación y Feedback
- Chat en tiempo real mediante WebSockets.
- Sistema de calificaciones y comentarios para cada servicio realizado.
- Notificaciones internas para actualizaciones de estado.

### 3.5 Asistente de IA (Kuntur AI)
- Chatbot integrado que analiza el catálogo de servicios.
- Recomendaciones personalizadas basadas en el lenguaje natural del usuario.
- Interfaz ejecutiva y profesional (Llama 3.3 via Groq).

## 4. Requerimientos No Funcionales
- **Seguridad:** Contraseñas cifradas con BCrypt, protección CSRF.
- **Escalabilidad:** Arquitectura en capas limpia.
- **Rendimiento:** Carga eficiente de recursos estáticos y consultas JPA optimizadas.

## 5. Roadmap
- **Fase 1:** Core de usuarios, servicios y seguridad. (Completado)
- **Fase 2:** Reservas, Calificaciones e integración de IA. (En progreso)
- **Fase 3:** Sistema de pagos integrado y despliegue en nube. (Futuro)
