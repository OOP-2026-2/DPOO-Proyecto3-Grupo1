# Proyecto 2 Club Deportivo Séneca

## Documentación incluida

- `Docs/Documentacion_Proyecto_2.docx.pdf`: documentación del Proyecto 2.
- `Docs/DPOO_Proyecto2.drawio.xml` y `UML/`: diagramas que venían en el repositorio del grupo.
- `Docs/Guia_Pruebas_Consola.pdf`: guía para probar la consola manualmente.
- `Docs/Revision_Base_Proyecto_3.md`: cambios de integración y medición de pruebas.

## Abrir en Eclipse sin Maven

1. Descomprime la carpeta. En Eclipse, selecciona **File > Import > General > Existing Projects into Workspace**. En **Select root directory**, elige la carpeta que contiene `.project`. Si Eclipse indica que ya existe un proyecto con el mismo nombre, usa otro workspace o retira el proyecto anterior del workspace sin borrar sus archivos.
2. En **Properties > Java Build Path** comprueba que aparecen `src`, `test`, **JRE System Library** y **JUnit 5**. El proyecto usa el JDK configurado en Eclipse (por ejemplo, Java 17 o 21); Maven no es necesario. Si falta JUnit, agrégalo con **Add Library > JUnit > JUnit 5**.
3. Para probar con datos de ejemplo, copia `datos_ejemplo` como `datos` en la raíz del proyecto. Si ya tienes una carpeta `datos`, usa una copia aparte para no sobrescribir tus datos.
4. Ejecuta `src/consola/Main.java` con **Run As > Java Application**. Sal con la opción `0` para guardar los cambios.
5. Ejecuta **Run As > JUnit Test** sobre la carpeta `test`. Usa la raíz del proyecto como directorio de trabajo para que las pruebas de integración encuentren `datos_ejemplo/`. En esta versión se ejecutaron **287 casos**. Consulta [la línea base de pruebas](Docs/Revision_Base_Proyecto_3.md) para ver qué cubren y qué falta. `bin/` es la salida de compilación y se mantiene fuera del repositorio.

## Usuarios de los datos de ejemplo

| Rol                      | Login                                                                          | Contraseña                                       |
| ------------------------ | ------------------------------------------------------------------------------ | ------------------------------------------------ |
| Administrador            | `admin`                                                                        | `admin123`                                       |
| Entrenador               | `carlos` / `diana`                                                             | `carlos123` / `diana123`                         |
| Fisioterapeuta           | `mateo`                                                                        | `mateo123`                                       |
| Socio                    | `ana`, `juan`, `camila`, `andres`, `valentina`, `santiago`, `isabela`, `tomas` | el login seguido de `123` (por ejemplo `ana123`) |
| Estudiante universitario | `sofia`                                                                        | `sofia123`                                       |
| Participante externo     | `pedro`                                                                        | `pedro123`                                       |

Los datos incluyen dos equipos de fútbol (uno incompleto), academias de tenis y tenis de mesa, una liga ASCUN con un partido jugado (un jugador quedó suspendido por tarjeta roja), dos torneos abiertos para el 29 de noviembre de 2026, el torneo «Relámpago de Tenis de mesa» del 15 de noviembre de 2026 con tres inscritos (ya se puede iniciar desde la opción 5 del administrador), una sesión de entrenamiento, inventario en tres ubicaciones, ventas de varios días para el reporte por fechas y pagos de mensualidad.
