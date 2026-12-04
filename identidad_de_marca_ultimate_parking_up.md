# Contexto de Entidad: Ultimate Parking (UP)

## 1. Descripción General
* **Nombre de la entidad:** Ultimate Parking
* **Siglas:** UP
* **Sector:** Gestión y administración de parqueos (estacionamientos) urbanos, comerciales y empresariales.
* **Propósito del documento:** Servir como contexto de diseño, identidad visual y tono de comunicación para el desarrollo de aplicaciones web y móviles en entornos académicos.
* **Enfoque:** Digital, funcional, moderno y directo. El diseño evita adornos innecesarios para priorizar la legibilidad, el contraste y la rapidez de uso en interfaces de usuario (UI).

---

## 2. Identidad Verbal y Tono de Comunicación
* **Personalidad de marca:** Confiable, ágil, tecnológico y ordenado.
* **Tono de voz:** Claro, directo e instructivo. Los textos en la interfaz (microcopy) deben ser breves para facilitar acciones rápidas (ej. "Reservar espacio", "Ticket activo", "Tiempo restante").
* **Uso del nombre:** 
  * Utilizar **Ultimate Parking** en pantallas de inicio (Splash screens), encabezados principales, pies de página y documentación formal.
  * Utilizar **UP** en iconos de aplicación, barras de navegación compactas (Navbars), insignias (badges) y tickets digitales.

---

## 3. Paleta de Colores (Entorno Digital)
La paleta está pensada para ofrecer un alto contraste, facilitando la lectura tanto en interiores como en exteriores (pantallas móviles bajo luz solar) y permitiendo identificar estados de disponibilidad de forma intuitiva.

### Colores Principales
* **Azul Asfalto (Primario):** `#1E293B` (Slate 800)
  * *Uso:* Barras de navegación, encabezados, textos principales y fondos en modo oscuro. Transmite solidez y profesionalismo.
* **Azul Eléctrico (Secundario / Acción):** `#2563EB` (Blue 600)
  * *Uso:* Botones principales (CTA), enlaces activos, indicadores de selección y elementos interactivos clave.

### Colores Neutros (Fondos y Superficies)
* **Blanco Puro:** `#FFFFFF`
  * *Uso:* Tarjetas (cards), contenedores de información y formularios.
* **Gris Neblina (Fondo base):** `#F8FAFC` (Slate 50)
  * *Uso:* Fondo general de las pantallas para reducir la fatiga visual.
* **Gris Borde:** `#CBD5E1` (Slate 300)
  * *Uso:* Líneas divisoras, bordes de inputs y contornos sutiles.

### Colores Semánticos (Estados de Parqueo)
Esenciales para la lógica de negocio de la aplicación (disponibilidad de plazas y alertas):
* **Verde Disponible (Éxito):** `#10B981` (Emerald 500) — *Indica espacios libres o pagos confirmados.*
* **Ámbar Alerta (Advertencia):** `#F59E0B` (Amber 500) — *Indica tiempo próximo a vencer o parqueo casi lleno.*
* **Rojo Ocupado (Error / Crítico):** `#EF4444` (Red 500) — *Indica espacios ocupados, tiempo excedido o errores de sistema.*

---

## 4. Tipografía
Se seleccionan fuentes gratuitas (Google Fonts) optimizadas para pantallas, de fácil integración en cualquier framework web o móvil (React, Flutter, Android, HTML/CSS).

* **Tipografía Principal (Títulos e Interfaz):** **Inter** o **Plus Jakarta Sans**
  * *Pesos recomendados:* Regular (400), Medium (500), SemiBold (600), Bold (700).
  * *Uso:* Títulos de pantallas, botones, etiquetas de menú y cuerpo de texto general.
* **Tipografía Secundaria (Datos Técnicos):** **JetBrains Mono** o **Roboto Mono**
  * *Pesos recomendados:* Medium (500), Bold (700).
  * *Uso:* Placas de vehículos (ej. `A-123456`), códigos de tickets, temporizadores, tarifas y códigos de plazas (ej. `NIVEL 1 - B04`).

---

## 5. Lineamientos de UI y Componentes (Guía Rápida)
Para mantener la coherencia entre los distintos proyectos académicos que utilicen esta marca:

1. **Concepto de Logotipo (Isotipo simple):** 
   * Un cuadrado con esquinas redondeadas (`border-radius: 12px`) en color **Azul Eléctrico (`#2563EB`)** con las letras **UP** en blanco, peso Bold, integrando sutilmente una línea inferior que simule el demarcado de un espacio de estacionamiento.
2. **Bordes y Sombras:**
   * Usar radios de borde moderados (`8px` para botones e inputs; `12px` para tarjetas).
   * Evitar sombras muy pronunciadas; preferir bordes sutiles (`1px solid #CBD5E1`) para separar elementos.
3. **Iconografía:**
   * Utilizar librerías de iconos lineales y limpias como **Lucide Icons**, **Heroicons** o **Material Symbols (Outlined)** con un grosor de trazo estándar (`1.5px` o `2px`).
4. **Prioridad de Información en Pantalla:**
   * En vistas de usuario conductor: Destacar siempre el **estado de disponibilidad**, el **tiempo transcurrido/restante** y el **costo acumulado**.
   * En vistas de administrador/operador: Priorizar tablas limpias, filtros rápidos por placa y botones de acción de fácil acceso (Entrada / Salida).