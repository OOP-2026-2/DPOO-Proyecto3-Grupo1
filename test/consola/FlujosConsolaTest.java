package consola;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

import clubdeportivo.ClubDeportivo;
import clubdeportivo.deportes.DeporteIndividual;
import clubdeportivo.instalaciones.Instalacion;
import clubdeportivo.instalaciones.Reserva;
import clubdeportivo.instalaciones.TipoInstalacion;
import tiendaclub.inventario.SugerenciaProducto;
import usuarios.tipos.ParticipanteExterno;
import usuarios.tipos.Socio;
import usuarios.tipos.empleados.Administrador;
import usuarios.tipos.empleados.Fisioterapeuta;

class FlujosConsolaTest {
    private final ClubDeportivo club = new ClubDeportivo();
    private final LocalDate nacimiento = LocalDate.of(2000, 1, 1);

    @Test
    void elAdministradorPuedeContinuarTrasIntentarRegistrarUnaUbicacionDuplicada() throws Exception {
        Administrador administrador = new Administrador("A1", "Administrador", nacimiento, "admin", "clave");
        club.registrarUsuario(administrador);

        String salida = ejecutar(new ConsolaAdministrador(club, administrador),
                "20", "Bodega", "20", "bodega", "20", "Tienda", "0");

        assertEquals(2, club.getUbicacionesInventario().size());
        assertTrue(salida.contains("No fue posible realizar la operación"));
        assertEquals("Tienda", club.getUbicacionesInventario().get(1).getNombre());
    }

    @Test
    void elEmpleadoPuedeRegistrarUnaSugerenciaConDescripcionQueIncluyeComa() throws Exception {
        Fisioterapeuta empleado = crearFisioterapeuta();
        ejecutar(new ConsolaEmpleado(club, empleado), "7", "Banda", "Elástica, de resistencia media", "0");

        assertEquals(1, club.getSugerenciasProducto().size());
        SugerenciaProducto sugerencia = club.getSugerenciasProducto().get(0);
        assertSame(empleado, sugerencia.getProponente());
        assertEquals("Elástica, de resistencia media", sugerencia.getDescripcion());
        assertTrue(sugerencia.estaPendiente());
    }

    @Test
    void elFisioterapeutaNoPuedeEntrarAlRegistroDeAsistencia() throws Exception {
        String salida = ejecutar(new ConsolaEmpleado(club, crearFisioterapeuta()), "12", "0");

        assertFalse(salida.contains("12. Registrar asistencia y evaluación"));
        assertTrue(salida.contains("Opción inválida"));
    }

    @Test
    void elParticipanteExternoNoPuedeEntrarAReservas() throws Exception {
        ParticipanteExterno externo = new ParticipanteExterno("P1", "Visitante", nacimiento,
                "visitante", "clave", "contacto@example.com");
        club.registrarUsuario(externo);

        String salida = ejecutar(new ConsolaParticipante(club, externo), "13", "0");

        assertFalse(salida.contains("13. Reservar instalación"));
        assertTrue(salida.contains("Opción inválida"));
        assertTrue(club.getReservas().isEmpty());
    }

    @Test
    void elSocioPuedeReservarYSeEvitaUnaSegundaReservaEnElMismoHorario() throws Exception {
        Socio socio = new Socio("S1", "Socio", nacimiento, "socio", "clave");
        club.registrarUsuario(socio);
        DeporteIndividual tenis = new DeporteIndividual("Tenis", 2);
        club.registrarDeporteIndividual(tenis);
        Instalacion cancha = new Instalacion("T1", TipoInstalacion.CANCHA_TENIS, 4, false, tenis);
        club.registrarInstalacion(cancha);
        LocalDate fecha = LocalDate.now().plusDays(3);

        String salida = ejecutar(new ConsolaParticipante(club, socio),
                "13", "T1", fecha.toString(), "10:00", "60", "2", "SENCILLOS",
                "13", "T1", fecha.toString(), "10:00", "60", "2", "SENCILLOS", "0");

        assertTrue(salida.contains("Reserva registrada correctamente"));
        assertTrue(salida.contains("No fue posible realizar la operación"));
        assertEquals(1, club.getReservas().size());
        Reserva reserva = club.getReservas().get(0);
        assertSame(socio, reserva.getSocio());
        assertSame(cancha, reserva.getInstalacion());
        assertEquals(LocalTime.of(10, 0), reserva.getHoraInicio());
    }

    private Fisioterapeuta crearFisioterapeuta() {
        Fisioterapeuta empleado = new Fisioterapeuta("E1", "Empleado", nacimiento,
                "empleado", "clave", "COD1");
        club.registrarUsuario(empleado);
        return empleado;
    }

    private String ejecutar(Subconsola consola, String... entradas) throws Exception {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        PrintStream salidaOriginal = System.out;
        try (Scanner scanner = new Scanner(String.join("\n", entradas) + "\n");
                PrintStream captura = new PrintStream(salida, true, "UTF-8")) {
            new InputHandler(scanner);
            System.setOut(captura);
            consola.ejecutar();
        } finally {
            System.setOut(salidaOriginal);
        }
        return salida.toString("UTF-8");
    }
}
