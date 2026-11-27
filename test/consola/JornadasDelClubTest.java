package consola;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Scanner;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import clubdeportivo.ClubDeportivo;
import clubdeportivo.entrenamientos.EstadoAsistencia;
import clubdeportivo.partidos.EstadoPartido;
import clubdeportivo.torneos.EstadoTorneo;
import clubdeportivo.torneos.Torneo;
import clubdeportivo.turnos.DiaSemana;
import clubdeportivo.turnos.EstadoSolicitud;
import clubdeportivo.turnos.Turno;
import tiendaclub.inventario.*;
import usuarios.tipos.Socio;
import usuarios.tipos.empleados.Administrador;
import usuarios.tipos.empleados.Entrenador;
import utilidades.persistencia.PersistenciaClub;

class JornadasDelClubTest {
    @TempDir Path temporal;

    private ClubDeportivo club;
    private ConsolaAdministrador consolaAdmin;
    private ConsolaEmpleado consolaEntrenador;
    private ConsolaParticipante consolaSocia;
    private Socio ana;

    @BeforeEach
    void cargarDatosDeEjemplo() throws Exception {
        club = new ClubDeportivo();
        new PersistenciaClub(Paths.get("datos_ejemplo")).cargar(club);
        consolaAdmin = new ConsolaAdministrador(club, (Administrador) club.buscarUsuario("A-001"));
        consolaEntrenador = new ConsolaEmpleado(club, (Entrenador) club.buscarUsuario("E-001"));
        ana = (Socio) club.buscarUsuario("S-001");
        consolaSocia = new ConsolaParticipante(club, ana);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6})
    void elAdministradorRegistraCadaTipoDeUsuario(int tipo) throws Exception {
        String[] extra = { "", "Uniandes\ncorreo@uniandes.edu.co\n", "3000000000\n", "DOC1\n", "DOC2\n", "" };
        ejecutar(consolaAdmin, "12", "" + tipo, "NUEVO", "Usuario de prueba", "2001-01-01",
                "usuarioNuevo", "clave", extra[tipo - 1] + "13\n0");
        assertNotNull(club.buscarUsuario("NUEVO"));
        assertEquals(new String[] { "Socio", "EstudianteUniversidad", "ParticipanteExterno",
                "Entrenador", "Fisioterapeuta", "Administrador" }[tipo - 1],
                club.buscarUsuario("NUEVO").getClass().getSimpleName());
        assertSame(club.buscarUsuario("NUEVO"), club.autenticar("usuarioNuevo", "clave"));
    }

    @Test
    void elAdministradorAbasteceYTrasladaSinPerderUnidades() throws Exception {
        String salida = ejecutar(consolaAdmin, "19", "Banda", "1", "10000", "Accesorios",
                "19", "Jugo", "2", "5000", "n", "19", "Barra", "3", "3000", "1", "Maní",
                "21", "Banda", "Bodega", "10", "8", "Banda", "Bodega", "Tienda", "4",
                "22", "9", "4", "0");

        Producto banda = club.buscarProducto("Banda");
        assertEquals(6, club.buscarExistencia(banda, club.buscarUbicacionInventario("Bodega")).getCantidad());
        assertEquals(4, club.buscarExistencia(banda, club.buscarUbicacionInventario("Tienda")).getCantidad());
        assertTrue(club.buscarProducto("Jugo") instanceof Bebida);
        assertTrue(((Snack) club.buscarProducto("Barra")).contieneAlergeno("Maní"));
        assertTrue(salida.contains("Traslado registrado correctamente"));
    }

    @Test
    void elAdministradorPuedeCompletarDosConfiguracionesDeTorneo() throws Exception {
        LocalDate fecha = LocalDate.now().plusDays(10);
        String liberacion = fecha.minusDays(2).toString();

        ejecutar(consolaAdmin, "1", "Fútbol", "MAYORES", "GRUPAL", "Copa grupal", fecha.toString(),
                "09:00", "12:00", "ELIMINACION_DIRECTA", "4", "COMPETITIVO", liberacion, "09:00", "0.5", "40000",
                "2", "Tenis", "INTERMEDIO", "DOBLES", "DOBLES", "Copa dobles", fecha.toString(),
                "13:00", "18:00", "TODOS_CONTRA_TODOS", "8", "RECREATIVO", liberacion, "09:00", "0.15", "30",
                "3", "0", "0", "0");

        assertEquals(40000, club.buscarTorneo("GRUPAL").getTarifaInscripcion(), 0.001);
        assertEquals(0, club.buscarTorneo("DOBLES").getTarifaInscripcion(), 0.001);
    }

    @Test
    void elAdministradorCierraUnTorneoConTresResultados() throws Exception {
        String torneo = "T-RELAMPAGO";
        String salida = ejecutar(consolaAdmin,
                "4", torneo, "5", torneo, "6", torneo, "1", "2-0", "6", torneo, "1", "2-0",
                "6", torneo, "1", "0-2", "7", torneo, "9", "2", "9", "3", "0");

        Torneo resultado = club.buscarTorneo(torneo);
        assertEquals(EstadoTorneo.FINALIZADO, resultado.getEstado());
        assertEquals(3, resultado.getEncuentros().size());
        assertTrue(salida.contains("Torneo finalizado correctamente"));
        Torneo restaurado = guardarYCargar().buscarTorneo(torneo);
        assertEquals(EstadoTorneo.FINALIZADO, restaurado.getEstado());
        assertEquals(3, restaurado.getEncuentros().size());
        assertEquals(resultado.getPremiosOtorgados().size(), restaurado.getPremiosOtorgados().size());
    }

    @Test
    void elEntrenadorSolicitaCambioYElAdministradorLoRechaza() throws Exception {
        ejecutar(consolaEntrenador, "5", "6", "1", "DOMINGO", "10:00", "13:00", "8", "0");
        assertEquals(1, club.getSolicitudesCambioTurno().size());
        assertEquals(EstadoSolicitud.PENDIENTE, club.getSolicitudesCambioTurno().get(0).getEstado());

        ejecutar(consolaAdmin, "10", "1", "2", "10", "0");

        assertEquals(EstadoSolicitud.RECHAZADA, club.getSolicitudesCambioTurno().get(0).getEstado());
        ClubDeportivo restaurado = guardarYCargar();
        assertEquals(EstadoSolicitud.RECHAZADA, restaurado.getSolicitudesCambioTurno().get(0).getEstado());
        assertSame(restaurado.buscarUsuario("A-001"), restaurado.getSolicitudesCambioTurno().get(0).getAdministradorDecision());
        assertEquals(LocalTime.of(8, 0), ((Entrenador) club.buscarUsuario("E-001")).getTurnos().get(0).getHoraInicio());
    }

    @Test
    void elAdministradorProcesaSugerenciasYConservaSoloElProductoAprobado() throws Exception {
        ejecutar(consolaEntrenador, "7", "Chaqueta", "Abrigo deportivo",
                "7", "Bombillo", "Accesorio eléctrico", "0");
        ejecutar(consolaAdmin, "11", "1", "1", "1", "15000", "Ropa", "11", "1", "2", "11", "0");

        assertEquals(EstadoSolicitud.APROBADA, club.getSugerenciasProducto().get(0).getEstado());
        assertNotNull(club.buscarProducto("Chaqueta"));
        assertEquals(EstadoSolicitud.RECHAZADA, club.getSugerenciasProducto().get(1).getEstado());
        assertNull(club.buscarProducto("Bombillo"));
        ClubDeportivo restaurado = guardarYCargar();
        assertSame(restaurado.buscarProducto("Chaqueta"), restaurado.getSugerenciasProducto().get(0).getProductoCreado());
        assertEquals(EstadoSolicitud.RECHAZADA, restaurado.getSugerenciasProducto().get(1).getEstado());
    }

    @Test
    void elEntrenadorRegistraLlegadaTardeYLaSociaConsultaLaEvaluacion() throws Exception {
        ejecutar(consolaEntrenador, "11", "12", "1", "1", "TARDE", "s", "4,5", "Buen desempeño", "n", "0");
        assertEquals(EstadoAsistencia.TARDE, club.getSesionesEntrenamiento().get(0).buscarRegistro(ana).getEstado());
        assertEquals(4.5, club.getSesionesEntrenamiento().get(0).buscarRegistro(ana).getNotaDesempeno(), 0.001);
        assertTrue(ejecutar(consolaSocia, "15", "0").contains("TARDE"));
        ClubDeportivo restaurado = guardarYCargar();
        assertEquals("Buen desempeño", restaurado.getSesionesEntrenamiento().get(0)
                .buscarRegistro((Socio) restaurado.buscarUsuario("S-001")).getComentario());
    }

    @Test
    void laSociaCompraConPuntosYConCodigoCompartido() throws Exception {
        int ventasAntes = club.getVentas().size();
        int aguaAntes = club.buscarExistencia(club.buscarProducto("Agua"),
                club.buscarUbicacionInventario("Cafetería")).getCantidad();
        String salida = ejecutar(consolaSocia, "10", "100", "2", "Cafetería", "Agua", "2", "n", "s",
                "11", "NO-VALIDO", "11", "CARLOS10", "1", "Tienda", "Camiseta Séneca", "1", "n", "0");

        assertEquals(ventasAntes + 2, club.getVentas().size());
        assertEquals(aguaAntes - 2, club.buscarExistencia(club.buscarProducto("Agua"),
                club.buscarUbicacionInventario("Cafetería")).getCantidad());
        assertEquals(100, club.getVentas().get(ventasAntes).getDescuento(), 0.001);
        assertTrue(club.getVentas().get(ventasAntes + 1).getDescuento() > 0);
        assertTrue(salida.contains("El código compartido no es válido"));
        ClubDeportivo restaurado = guardarYCargar();
        assertEquals(ventasAntes + 2, restaurado.getVentas().size());
        assertEquals(club.getVentas().get(ventasAntes).getTotal(), restaurado.getVentas().get(ventasAntes).getTotal(), 0.001);
    }

    @Test
    void elAdministradorConsultaYRegistraPagosQuePuedeVerLaSocia() throws Exception {
        String periodo = YearMonth.now().plusMonths(1).toString();
        int pagosAntes = club.getPagosMensualidad().size();
        ejecutar(consolaAdmin, "35", "S-001", periodo, "125000", "36", "0");
        assertEquals(pagosAntes + 1, club.getPagosMensualidad().size());
        assertTrue(ejecutar(consolaSocia, "16", "0").contains(periodo));
    }

    @Test
    void elAdministradorPublicaUnResultadoYPresentaLasEstadisticas() throws Exception {
        String salida = ejecutar(consolaAdmin, "33", "1", "1", "3-1", "s", "1",
                "1", "1", "1", "0", "n", "34", "0");

        assertEquals(EstadoPartido.FINALIZADO, club.getPartidos().get(1).getEstado());
        assertEquals("3-1", club.getPartidos().get(1).getMarcadorFinal());
        assertEquals(1, club.getPartidos().get(1).getEstadisticas().size());
        assertTrue(salida.contains("Resultado registrado"));
    }

    @Test
    void losReportesMuestranLosDatosRegistrados() throws Exception {
        String salida = ejecutar(consolaAdmin, "9", "1", "9", "5", "2026-11-01", "2026-11-30",
                "9", "6", "9", "7", "18", "23", "E-001", "DOMINGO", "10:00", "12:00", "24", "0");

        assertTrue(salida.contains("Ventas del 2026-11-01 al 2026-11-30: 4"));
        assertTrue(salida.contains("RANKING DE EQUIPOS"));
        assertTrue(salida.contains("Juan Díaz"));
        assertTrue(salida.contains("Turno asignado correctamente"));
    }

    @Test
    void elAdministradorConfiguraInstalacionesAcademiasYPlantillas() throws Exception {
        ejecutar(consolaAdmin, "14", "Voleibol", "2", "3", "n", "1", "Colocador",
                "15", "Pádel", "3", "17", "PADEL-1", "CANCHA_PADEL", "4", "s", "s", "Pádel",
                "27", "Pádel", "S-001", "PRINCIPIANTE",
                "16", "Voleibol", "Equipo A", "MAYORES", "2", "s", "S-001", "1", "1",
                "s", "S-002", "1", "2",
                "25", "Equipo A", "2", "S-002", "26", "Equipo A", "n", "18", "0");

        assertTrue(club.buscarEquipo("Equipo A").isActivo());
        assertEquals(1, club.buscarEquipo("Equipo A").getJugadoresHabilitados().size());
        assertSame(club.buscarDeporteIndividual("Pádel"), club.buscarInstalacion("PADEL-1").getDisciplina());
        assertTrue(ejecutar(consolaSocia, "14", "0").contains("Pádel"));
        ejecutar(consolaAdmin, "26", "Equipo A", "s", "0");
        assertFalse(club.buscarEquipo("Equipo A").isActivo());
    }

    @Test
    void unaCompetenciaNuevaRecibeNominaYPartidoOficial() throws Exception {
        String anio = String.valueOf(LocalDate.now().getYear());
        String fecha = LocalDate.now().plusDays(4).toString();
        String salida = ejecutar(consolaAdmin, "30", "Fútbol", "Liga nueva", "Organizador", anio,
                "MAYORES", "ASCUN", "LIGA", "31", "2", "Séneca FC", "s", "1", "n",
                "32", "1", "2", "1", fecha, "Rival", "Estadio", "34", "0");
        assertEquals(3, club.getPartidos().size());
        assertTrue(salida.contains("Partido programado:"));
        assertTrue(salida.contains("Nómina: Ana Pérez"));
    }

    @Test
    void unaPracticaRechazaParticipanteDesconocidoYPermiteRegistrarResultado() throws Exception {
        String fecha = LocalDate.now().plusDays(4).toString();
        String salida = ejecutar(consolaAdmin, "32", "3", "Tenis", "SENCILLOS", fecha,
                "NO-EXISTE", "S-001", "S-002",
                "33", "2", "1", "2-1", "s", "1", "2", "12", "3", "1", "n",
                "34", "0");
        assertTrue(salida.contains("No existe un usuario con ese ID"));
        assertEquals("2-1", club.getPartidos().get(2).getMarcadorFinal());
        assertEquals(1, club.getPartidos().get(2).getEstadisticas().size());
        assertEquals(1, guardarYCargar().getPartidos().get(2).getEstadisticas().size());
    }

    @Test
    void laSociaInscribeYRetiraASuEquipoEnUnTorneoAbierto() throws Exception {
        registrarTorneoFuturoDeConjunto();
        String salida = ejecutar(consolaSocia, "3", "GRUPAL", "1", "REGULAR", "4", "5", "1", "0");
        Torneo torneo = club.buscarTorneo("GRUPAL");
        assertEquals(1, torneo.getInscripciones().size());
        assertFalse(torneo.getInscripciones().get(0).estaActiva());
        assertTrue(salida.contains("Equipo inscrito correctamente"));
    }

    @Test
    void unEmpleadoYUnaSociaPuedenConsultarInscribirseYRetirarseDeSencillos() throws Exception {
        LocalDate fecha = LocalDate.now().plusDays(9).with(java.time.temporal.TemporalAdjusters.next(
                java.time.DayOfWeek.SUNDAY));
        ejecutar(consolaAdmin, "2", "Tenis", "INTERMEDIO", "SENCILLOS",
                "SENCILLOS", "Copa sencillos", fecha.toString(), "09:00", "12:00",
                "TODOS_CONTRA_TODOS", "8", "RECREATIVO", fecha.minusDays(1).toString(),
                "09:00", "0.15", "30", "0");
        String salidaSocia = ejecutar(consolaSocia, "1", "0", "0", "2", "SENCILLOS", "REGULAR", "4", "5", "1", "0");
        String salidaEmpleado = ejecutar(consolaEntrenador, "1", "0", "0", "2", "SENCILLOS", "REGULAR",
                "3", "4", "1", "0");
        assertTrue(salidaSocia.contains("Inscripción retirada correctamente"));
        assertTrue(salidaEmpleado.contains("Inscripción retirada correctamente"));
        assertEquals(2, club.buscarTorneo("SENCILLOS").getInscripciones().size());
        assertEquals(0, club.buscarTorneo("SENCILLOS").getInscripcionesActivas().size());
    }

    @Test
    void elAdministradorProgramaUnaSesionIndividualParaUnaSociaHabilitada() throws Exception {
        LocalDate fecha = LocalDate.now().plusDays(4).with(java.time.temporal.TemporalAdjusters.next(
                java.time.DayOfWeek.MONDAY));
        String salida = ejecutar(consolaAdmin, "28", "E-001", "TENIS-1", fecha.toString(), "09:00", "60",
                "2", "Tenis", "INDIVIDUAL", "S-001", "29", "s", fecha.toString(), "0");
        assertEquals(1, club.consultarSesiones(fecha).size());
        assertEquals(EstadoAsistencia.PENDIENTE, club.consultarSesiones(fecha).get(0).buscarRegistro(ana).getEstado());
        assertTrue(salida.contains("Sesión programada:"));
        assertEquals(1, guardarYCargar().consultarSesiones(fecha).size());
    }

    @Test
    void elAdministradorCancelaUnPartidoSinPublicarMarcador() throws Exception {
        ejecutar(consolaAdmin, "33", "1", "2", "0");
        assertEquals(EstadoPartido.CANCELADO, club.getPartidos().get(1).getEstado());
        assertNull(club.getPartidos().get(1).getMarcadorFinal());
    }

    @Test
    void unaCompraDeEmpleadoAplicaElDescuentoYCompruebaElInventario() throws Exception {
        int ventas = club.getVentas().size();
        String salida = ejecutar(consolaEntrenador, "9", "Tienda", "Balón de fútbol", "100", "n",
                "9", "Tienda", "Balón de fútbol", "1", "n", "0");
        assertTrue(salida.contains("No fue posible realizar la operación"));
        assertEquals(ventas + 1, club.getVentas().size());
        assertTrue(club.getVentas().get(ventas).getDescuento() > 0);
        assertEquals(2, club.buscarExistencia(club.buscarProducto("Balón de fútbol"),
                club.buscarUbicacionInventario("Tienda")).getCantidad());
    }

    @Test
    void losMenusPermitenConsultarUnClubSinRegistros() throws Exception {
        ClubDeportivo vacio = new ClubDeportivo();
        ConsolaAdministrador admin = new ConsolaAdministrador(vacio,
                (Administrador) club.buscarUsuario("A-001"));
        String salidaAdmin = ejecutar(admin, "3", "0", "0", "4", "5", "6", "7",
                "8", "9", "5", "9", "7", "10", "11", "13", "16", "18", "21", "22", "23", "24",
                "25", "26", "27", "28", "29", "n", "30", "31", "33", "34", "36", "99", "0");
        assertTrue(salidaAdmin.contains("No hay torneos"));
        assertTrue(salidaAdmin.contains("No hay ventas registradas"));
        assertTrue(salidaAdmin.contains("No hay partidos programados"));
        assertTrue(salidaAdmin.contains("No hay pagos registrados"));
        assertTrue(salidaAdmin.contains("Opción inválida"));

        Socio socio = new Socio("NUEVO", "Socio nuevo", LocalDate.of(2001, 1, 1), "nuevo", "clave");
        String salidaSocio = ejecutar(new ConsolaParticipante(vacio, socio), "1", "0", "0", "2", "3",
                "4", "5", "6", "7", "8", "10", "12", "13", "14", "15", "16", "0");
        assertTrue(salidaSocio.contains("No tienes inscripciones"));
        assertTrue(salidaSocio.contains("No tienes bonos disponibles"));
        assertTrue(salidaSocio.contains("No tienes puntos disponibles"));
        assertTrue(salidaSocio.contains("No hay instalaciones registradas"));

        Entrenador entrenador = new Entrenador("NUEVOE", "Entrenador nuevo",
                LocalDate.of(1990, 1, 1), "nuevoe", "clave", "NUEVO1");
        String salidaEmpleado = ejecutar(new ConsolaEmpleado(vacio, entrenador),
                "1", "0", "0", "2", "3", "4", "5", "6", "8", "10", "11", "12", "0");
        assertTrue(salidaEmpleado.contains("No tienes turnos asignados"));
        assertTrue(salidaEmpleado.contains("No tienes sesiones de entrenamiento programadas"));
    }

    @Test
    void elAdministradorApruebaUnCambioSinDejarElTurnoOriginalSinCobertura() throws Exception {
        ejecutar(consolaEntrenador, "6", "1", "DOMINGO", "10:00", "13:00", "0");
        String intento = ejecutar(consolaAdmin, "10", "1", "1", "0");
        assertTrue(intento.contains("El cambio no conserva la cobertura mínima"));
        assertEquals(EstadoSolicitud.PENDIENTE, club.getSolicitudesCambioTurno().get(0).getEstado());

        Entrenador respaldo = new Entrenador("E-003", "Entrenador de respaldo",
                LocalDate.of(1990, 1, 1), "respaldo", "clave", "COD3");
        club.registrarUsuario(respaldo);
        club.asignarTurno(respaldo, new Turno(DiaSemana.LUNES, LocalTime.of(8, 0), LocalTime.of(14, 0)));
        String salida = ejecutar(consolaAdmin, "10", "1", "1", "24", "0");
        assertTrue(salida.contains("Solicitud aprobada correctamente"));
        assertEquals(EstadoSolicitud.APROBADA, club.getSolicitudesCambioTurno().get(0).getEstado());
        ClubDeportivo restaurado = guardarYCargar();
        Entrenador entrenador = (Entrenador) restaurado.buscarUsuario("E-001");
        assertTrue(entrenador.getTurnos().stream().anyMatch(turno ->
                turno.getDiaSemana().name().equals("DOMINGO") && turno.getHoraInicio().equals(LocalTime.of(10, 0))));
        assertEquals(EstadoSolicitud.APROBADA, restaurado.getSolicitudesCambioTurno().get(0).getEstado());
    }

    @Test
    void elSocioVeLaCanchaOcupadaLuegoDeReservarlaParaUnEquipo() throws Exception {
        String fecha = LocalDate.now().plusDays(4).toString();
        String salida = ejecutar(consolaSocia, "12", "CANCHA-1", fecha, "11:00", "60",
                "13", "CANCHA-1", fecha, "11:00", "60", "5", "Fútbol",
                "12", "CANCHA-1", fecha, "11:00", "60", "0");

        assertTrue(salida.contains("La instalación está disponible"));
        assertTrue(salida.contains("La instalación no está disponible"));
        assertEquals(5, club.getReservas().get(0).getNumeroJugadores());
        assertEquals(1, guardarYCargar().getReservas().size());
    }

    @Test
    void unSocioGanadorUsaElBonoUnaSolaVezYElEstadoPersiste() throws Exception {
        String id = "T-RELAMPAGO";
        Torneo torneo = club.buscarTorneo(id);
        club.iniciarTorneo(torneo);
        Socio andres = (Socio) club.buscarUsuario("S-004");
        for (clubdeportivo.torneos.EncuentroTorneo encuentro : torneo.getEncuentros()) {
            String marcador = encuentro.getInscripcionVisitante().getDescripcion().contains(andres.getNombre())
                    ? "0-2" : "2-0";
            club.registrarResultadoEncuentro(encuentro, marcador);
        }
        club.finalizarTorneo(torneo);
        assertEquals(1, andres.getBonosDisponibles().size());
        int cantidadVentas = club.getVentas().size();

        String salida = ejecutar(new ConsolaParticipante(club, andres), "6",
                "7", "1", "1", "Tienda", "Camiseta Séneca", "1", "n", "7", "0");

        assertTrue(salida.contains("No tienes bonos disponibles"));
        assertEquals(cantidadVentas + 1, club.getVentas().size());
        assertTrue(club.getVentas().get(cantidadVentas).getDescuento() > 0);
        ClubDeportivo restaurado = guardarYCargar();
        assertTrue(((Socio) restaurado.buscarUsuario("S-004")).getBonosDisponibles().isEmpty());
        assertEquals(club.getVentas().get(cantidadVentas).getDescuento(),
                restaurado.getVentas().get(cantidadVentas).getDescuento(), 0.001);
    }

    @Test
    void sePuedenRegistrarLasEstadisticasDeBaloncestoEnUnPartidoInterno() throws Exception {
        String fecha = LocalDate.now().plusDays(3).toString();
        ejecutar(consolaAdmin, "16", "Baloncesto", "Azul", "MAYORES", "5",
                "s", "S-001", "1", "1", "s", "S-002", "1", "2", "s", "S-003", "1", "3",
                "s", "S-004", "1", "4", "s", "S-005", "1", "5",
                "16", "Baloncesto", "Verde", "MAYORES", "5",
                "s", "S-006", "1", "6", "s", "S-007", "1", "7", "s", "S-008", "1", "8", "n",
                "12", "1", "S-009", "Jugador nueve", "2000-01-01", "jugador9", "clave",
                "12", "1", "S-010", "Jugador diez", "2000-01-01", "jugador10", "clave",
                "25", "Verde", "1", "s", "S-009", "1", "9", "s", "S-010", "1", "10",
                "32", "2", "Azul", "Verde", fecha, "PRACTICA",
                "33", "2", "1", "66-50", "s", "1", "18", "5", "n", "34", "0");
        ClubDeportivo restaurado = guardarYCargar();
        clubdeportivo.partidos.estadisticas.EstadisticaBaloncesto estadistica =
                (clubdeportivo.partidos.estadisticas.EstadisticaBaloncesto)
                        restaurado.getPartidos().get(2).buscarEstadistica((Socio) restaurado.buscarUsuario("S-001"));
        assertEquals(18, estadistica.getPuntos());
        assertEquals(5, estadistica.getRebotes());
        assertEquals("66-50", restaurado.getPartidos().get(2).getMarcadorFinal());
    }

    @Test
    void unPartidoDeTenisDeMesaMuestraYPersisteSetsYPuntos() throws Exception {
        ejecutar(consolaAdmin, "27", "Tenis de mesa", "S-001", "PRINCIPIANTE",
                "32", "3", "Tenis de mesa", "SENCILLOS", LocalDate.now().plusDays(3).toString(), "S-001", "S-004",
                "33", "2", "1", "2-0", "s", "1", "2", "22", "n", "34", "0");
        ClubDeportivo restaurado = guardarYCargar();
        clubdeportivo.partidos.estadisticas.EstadisticaTenisMesa estadistica =
                (clubdeportivo.partidos.estadisticas.EstadisticaTenisMesa)
                        restaurado.getPartidos().get(2).buscarEstadistica((Socio) restaurado.buscarUsuario("S-001"));
        assertEquals(2, estadistica.getSetsGanados());
        assertEquals(22, estadistica.getPuntosTotales());
    }

    private void registrarTorneoFuturoDeConjunto() throws Exception {
        LocalDate fecha = LocalDate.now().plusDays(10);
        ejecutar(consolaAdmin, "1", "Fútbol", "MAYORES", "GRUPAL", "Copa grupal", fecha.toString(),
                "09:00", "12:00", "ELIMINACION_DIRECTA", "4", "COMPETITIVO",
                fecha.minusDays(2).toString(), "09:00", "0.5", "40000", "0");
    }

    private ClubDeportivo guardarYCargar() throws Exception {
        PersistenciaClub persistencia = new PersistenciaClub(temporal);
        persistencia.guardar(club);
        ClubDeportivo restaurado = new ClubDeportivo();
        persistencia.cargar(restaurado);
        return restaurado;
    }

    private String ejecutar(Subconsola consola, String... entradas) throws Exception {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (Scanner lector = new Scanner(String.join("\n", entradas) + "\n");
                PrintStream captura = new PrintStream(salida, true, "UTF-8")) {
            new InputHandler(lector);
            System.setOut(captura);
            consola.ejecutar();
        } finally {
            System.setOut(original);
        }
        return salida.toString("UTF-8");
    }
}
