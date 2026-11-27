# Base del Proyecto 3: ejecución y pruebas

Se tomó el ZIP del grupo como punto de partida. Se retiraron dos paquetes antiguos que duplicaban las clases de partidos y estadísticas. El código vigente sigue en `clubdeportivo.partidos` y `clubdeportivo.partidos.estadisticas`. La copia anterior de `PartidoOficial` usaba un tipo incompatible con `Competencia.actualizarTabla` e impedía una compilación limpia. Se configuró Eclipse con JUnit 5 y se retiró `pom.xml`. Se conservaron el dominio vigente, la consola y la persistencia.

## Verificación

Compilación limpia con Eclipse Compiler for Java, nivel de lenguaje 8, bajo Java 21. Los casos se ejecutaron con JUnit 5 y la cobertura se midió con JaCoCo, sobre las clases de producción.

| Métrica | Pruebas originales con la compilación corregida | Pruebas ampliadas |
|---|---:|---:|
| Casos aprobados | 232 / 232 | 246 / 246 |
| Líneas ejecutadas | 4.193 / 8.352 (50,20 %) | 4.464 / 8.352 (53,45 %) |
| Ramas ejecutadas | 2.080 / 4.594 (45,28 %) | 2.176 / 4.594 (47,37 %) |
| Líneas fuera de las consolas y los puntos de entrada en consola | 4.126 / 6.188 (66,68 %) | 4.228 / 6.188 (68,33 %) |

También se ejecutó `consola.Main` con una copia de `datos_ejemplo`: se comprobó el ingreso como administrador, entrenador y socio, y el guardado al salir de los tres menús. El porcentaje de cobertura indica qué se ejecutó; no demuestra por sí solo que cada regla esté comprobada.

## Casos agregados

- `FlujosConsolaTest`: manejo de una ubicación duplicada sin cerrar el menú, sugerencia con descripción que contiene una coma, opción de asistencia rechazada para un fisioterapeuta, reservas bloqueadas para un participante externo y rechazo de una reserva superpuesta.
- `EstadisticasDeportivasTest`: registro de estadísticas de tenis de mesa y pádel, y rechazo de estadísticas de voleibol dentro de un partido individual.
- `ConsultasYRestriccionesTest`: límites de una reserva activa, cruces de turnos, restricción de bebidas calientes y rechazo de una sugerencia sin crear el producto.

## Prioridades siguientes

| Área | Casos que conviene añadir |
|---|---|
| Acceso, roles y navegación | Credenciales incorrectas y rol incorrecto; después, repetir estas comprobaciones en Swing. Probar rechazo de operaciones y recuperación sin perder los datos ingresados. |
| Persistencia | Ida y vuelta de sesiones y solicitudes de turno con relaciones y estados; probar referencias faltantes y comprobar que una carga fallida no sobrescriba archivos existentes. |
| Entrenamientos y turnos | Probar filtro de sesiones por fecha y cambios de turno con cobertura exactamente en el mínimo permitido. |
| Deportes, inventario y ventas | Probar consultas de suspendidos y verificar operaciones rechazadas sin cambios de existencias, puntos, bonos o ventas. |
| Interfaz gráfica y reportes | Mantener un mapa de opciones de consola a pantallas para conservar funcionalidades. Probar cálculos y filtros con datos controlados; comprobar manualmente que las pantallas muestren los resultados. |

Conviene priorizar reglas, errores y flujos completos. Las pruebas de la lógica deben seguir sirviendo después de sustituir las consolas por Swing.

## Registro de uso de inteligencia artificial

Conservar esta entrada para el anexo final. Solicitud: «aqui esta hasta ahora no me gusta el maven y mis compañeros no lo usaron priemro hay que mejorar tod incluyendo las pruebas que no cubren todo el programa. espero que esto te ayude». Uso: revisión de compilación y dependencias, preparación de archivos de Eclipse, apoyo a pruebas de regresión y medición de cobertura. No se implementaron reglas nuevas ni funcionalidades de Swing en esta revisión.

## Segunda ampliación: meta de cobertura global

Se ejecutaron **287 de 287 casos de JUnit**. La medición comprende todo el código de producción compilado desde `src`, incluidos los puntos de entrada y las consolas, y excluye únicamente las clases de prueba. Se usó Eclipse Compiler for Java con nivel 8 y Java 21, JUnit 5 y JaCoCo. No se requiere Maven.

| Métrica | Antes de esta ampliación | Segunda ampliación |
|---|---:|---:|
| Casos aprobados | 246 de 246 | 287 de 287 |
| Líneas ejecutadas | 4.464 / 8.352 (53,45 %) | 6.794 / 8.363 (81,24 %) |
| Instrucciones ejecutadas | — | 28.883 / 33.779 (85,51 %) |
| Ramas ejecutadas | 2.176 / 4.594 (47,37 %) | 3.220 / 4.594 (70,09 %) |

**Meta pendiente:** superar el 90 % global. Con el tamaño actual se requieren al menos 7.527 líneas ejecutadas; faltan 733. Contar casos aprobados o métodos invocados no sustituye esta medición.

- `JornadasDelClubTest`: recorridos del administrador, empleado y socio, incluidas compras, reservas, participantes, torneos, mensualidades, competencias y entrenamientos. Algunos recorridos verifican que el resultado siga existiendo después de guardar y cargar.
- `AccesoConPersistenciaTest`: credenciales y rol incorrectos, acceso por rol, alta del primer administrador y protección de los archivos ante una carga fallida. Los puntos de entrada aceptan internamente un objeto `PersistenciaClub` para hacer estas pruebas con carpetas temporales. El constructor público sigue leyendo `datos/`.
- `EstadosInscripcionTest`: suspensión, retiro y reactivación en equipos, academias y competencias, con conservación de la nómina al guardar y cargar.

Para trabajo posterior, abrir el informe JaCoCo por clase y empezar por `ClubDeportivo` (249 líneas pendientes), `PersistenciaClub` (174), `Torneo` (106) y `ConsolaAdministrador` (121). Son buenos candidatos los datos históricos con relaciones faltantes o estados distintos, las restricciones que bloquean cambios en torneos y los caminos de cancelación de la interfaz. El informe HTML muestra las líneas individuales. Las pruebas nuevas leen `datos_ejemplo/` y escriben exclusivamente en carpetas temporales.

Entrada para el anexo de inteligencia artificial: «para que corra tiene que ser mayor a 90% de las pruebas Junit en total corbetura me gustaria la mayor cobertura posible». Uso: diagnóstico de cobertura, nuevas pruebas de regresión, ajuste de los constructores de inicio para aislar la persistencia y medición de resultados. Las reglas del dominio se mantuvieron.
