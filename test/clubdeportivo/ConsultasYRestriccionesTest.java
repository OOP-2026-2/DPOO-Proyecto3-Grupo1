package clubdeportivo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import clubdeportivo.deportes.DeporteIndividual;
import clubdeportivo.deportes.Modalidad;
import clubdeportivo.instalaciones.Instalacion;
import clubdeportivo.instalaciones.Reserva;
import clubdeportivo.instalaciones.TipoInstalacion;
import clubdeportivo.turnos.DiaSemana;
import clubdeportivo.turnos.EstadoSolicitud;
import clubdeportivo.turnos.Turno;
import tiendaclub.inventario.ArticuloTienda;
import tiendaclub.inventario.Bebida;
import tiendaclub.inventario.SugerenciaProducto;
import usuarios.tipos.Socio;
import usuarios.tipos.empleados.Administrador;
import usuarios.tipos.empleados.Entrenador;

class ConsultasYRestriccionesTest {
    private final ClubDeportivo club = new ClubDeportivo();
    private final LocalDate nacimiento = LocalDate.of(2000, 1, 1);

    @Test
    void unaReservaEstaActivaDesdeElInicioHastaAntesDeSuHoraFinal() throws Exception {
        Socio socio = new Socio("S1", "Socio Uno", nacimiento, "socio1", "clave");
        Socio otro = new Socio("S2", "Socio Dos", nacimiento, "socio2", "clave");
        club.registrarUsuario(socio);
        club.registrarUsuario(otro);
        DeporteIndividual tenis = new DeporteIndividual("Tenis", 2);
        club.registrarDeporteIndividual(tenis);
        Instalacion cancha = new Instalacion("T1", TipoInstalacion.CANCHA_TENIS, 4, false, tenis);
        club.registrarInstalacion(cancha);
        LocalDate fecha = LocalDate.now().plusDays(3);
        LocalTime inicio = LocalTime.of(10, 0);
        Reserva reserva = new Reserva(socio, cancha, fecha, inicio, 60, 2, Modalidad.SENCILLOS);
        club.registrarReserva(reserva);

        assertNull(club.buscarReservaActiva(socio, fecha, inicio.minusMinutes(1)));
        assertSame(reserva, club.buscarReservaActiva(socio, fecha, inicio));
        assertNull(club.buscarReservaActiva(socio, fecha, inicio.plusHours(1)));
        assertNull(club.buscarReservaActiva(socio, fecha.plusDays(1), inicio));
        assertNull(club.buscarReservaActiva(otro, fecha, inicio));
    }

    @Test
    void disponibilidadDeEmpleadoDistingueUnCruceDeUnTurnoContiguo() {
        Entrenador empleado = new Entrenador("E1", "Entrenador", nacimiento, "empleado", "clave", "COD1");
        club.registrarUsuario(empleado);
        LocalDate lunes = LocalDate.of(2026, 11, 30);
        club.asignarTurno(empleado, new Turno(DiaSemana.LUNES, LocalTime.of(9, 0), LocalTime.of(11, 0)));

        assertFalse(club.empleadoDisponible(empleado, lunes, LocalTime.of(10, 30), LocalTime.of(11, 30)));
        assertTrue(club.empleadoDisponible(empleado, lunes, LocalTime.of(11, 0), LocalTime.of(12, 0)));
        assertTrue(club.empleadoDisponible(empleado, lunes.plusDays(1),
                LocalTime.of(10, 30), LocalTime.of(11, 30)));
        assertThrows(IllegalArgumentException.class,
                () -> club.empleadoDisponible(empleado, lunes, LocalTime.NOON, LocalTime.NOON));
    }

    @ParameterizedTest
    @EnumSource(value = TipoInstalacion.class, names = { "CANCHA_PADEL", "MESA_TENIS_MESA" })
    void laRestriccionDeBebidasDependeDeLaTemperatura(TipoInstalacion tipo) {
        Instalacion instalacion = new Instalacion("I1", tipo, 4, true);

        assertThrows(IllegalArgumentException.class,
                () -> club.validarIngresoProducto(new Bebida("Té", 3000, true), instalacion));
        assertDoesNotThrow(
                () -> club.validarIngresoProducto(new Bebida("Agua", 3000, false), instalacion));
    }

    @Test
    void unaBebidaCalientePuedeEntrarAUnaMesaNoTechada() {
        Instalacion instalacion = new Instalacion("I1", TipoInstalacion.MESA_TENIS_MESA, 4, false);
        assertDoesNotThrow(
                () -> club.validarIngresoProducto(new Bebida("Té", 3000, true), instalacion));
    }

    @Test
    void unaSugerenciaRechazadaNoSePuedeAprobarDespues() {
        Administrador administrador = new Administrador("A1", "Administrador", nacimiento, "admin", "clave");
        Entrenador proponente = new Entrenador("E1", "Entrenador", nacimiento, "empleado", "clave", "COD1");
        club.registrarUsuario(administrador);
        club.registrarUsuario(proponente);
        SugerenciaProducto sugerencia = new SugerenciaProducto("Banda", "Banda elástica", proponente);
        club.registrarSugerencia(sugerencia);

        club.rechazarSugerencia(sugerencia, administrador);

        assertEquals(EstadoSolicitud.RECHAZADA, sugerencia.getEstado());
        assertSame(administrador, sugerencia.getAdministrador());
        assertThrows(IllegalStateException.class, () -> club.aprobarSugerencia(
                sugerencia, administrador, new ArticuloTienda("Banda", 6000, "Accesorios")));
        assertNull(club.buscarProducto("Banda"));
    }
}
