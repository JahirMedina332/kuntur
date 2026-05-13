# Product Requirements Document (PRD) - Kuntur

## 1. Visión del Producto
Kuntur es un marketplace que centraliza la oferta y demanda de servicios profesionales, permitiendo a los usuarios contratar expertos de confianza de manera rápida y segura, con el apoyo de un asistente virtual inteligente.

## 2. Objetivos
- Facilitar la visibilidad de trabajadores independientes y pequeñas empresas.
- Proveer un sistema de reservas intuitivo y trazable.
- Implementar comunicación directa y en tiempo real entre las partes.
- Utilizar IA para mejorar la precisión en las recomendaciones de servicios.

## 3. Perfiles de Usuario
### Cliente
- Busca servicios por categorías.
- Consulta al asistente de IA para recomendaciones.
- Realiza reservas y gestiona sus citas.
- Califica los servicios recibidos.

### Proveedor
- Publica y gestiona su catálogo de servicios.
- Recibe y confirma reservas.
- Gestiona su perfil profesional y reputación.

### Administrador
- Modera contenidos y usuarios.
- Gestiona las categorías globales.

## 4. Requerimientos Funcionales
### RF1: Autenticación y Autorización
- Registro de usuarios con validación de datos.
- Login seguro con Spring Security.
- Dashboards diferenciados por rol.

### RF2: Gestión de Servicios
- CRUD de servicios para proveedores.
- Galería de imágenes y descripciones detalladas.
- Clasificación por categorías.

### RF3: Sistema de Reservas
- Selección de fechas y horarios.
- Estados de reserva: Pendiente, Confirmada, Completada, Cancelada.

### RF4: Chat en Tiempo Real
- Mensajería instantánea mediante WebSockets.
- Historial de conversaciones guardado en base de datos.

### RF5: Asistente Virtual (IA)
- Integración con LLM para responder dudas sobre los servicios disponibles.
- Análisis de lenguaje natural para sugerir el mejor proveedor.

## 5. Requerimientos No Funcionales
- **Seguridad:** Encriptación de contraseñas con BCrypt.
- **Usabilidad:** Interfaz limpia y responsive.
- **Disponibilidad:** Sistema preparado para despliegue en contenedores.

## 6. Roadmap
- **Q1:** Lanzamiento del MVP con servicios y chat.
- **Q2:** Integración total de la IA y sistema de calificaciones.
- **Q3:** Procesamiento de pagos y App móvil.
