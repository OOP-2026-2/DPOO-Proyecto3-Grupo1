package clubdeportivo;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import clubdeportivo.competencias.Competencia;
import clubdeportivo.competencias.InscripcionCompetencia;
import clubdeportivo.deportes.DeporteIndividual;
import clubdeportivo.deportes.Equipo;
import clubdeportivo.deportes.EstadoInscripcion;
import clubdeportivo.deportes.InscripcionAcademia;
import clubdeportivo.deportes.InscripcionEquipo;
import clubdeportivo.deportes.Nivel;
import clubdeportivo.deportes.Posicion;
import usuarios.tipos.Socio;
import utilidades.persistencia.PersistenciaClub;

class EstadosInscripcionTest {
    @TempDir Path temporal;
    private ClubDeportivo club;
    private Equipo equipo;
    private Socio ana;
    private Socio juan;
    private Competencia liga;

    @BeforeEach
    void preparar() throws Exception {
        club = new ClubDeportivo();
        new PersistenciaClub(Paths.get("datos_ejemplo")).cargar(club);
        equipo = club.buscarEquipo("Séneca FC");
        liga = club.getCompetencias().get(0);
        ana = (Socio) club.buscarUsuario("S-001");
        juan = (Socio) club.buscarUsuario("S-002");
    }

    @Test
    void unJugadorSuspendidoConservaSuCamisetaPeroNoEntraEnLaNomina() {
        InscripcionEquipo inscripcion = equipo.buscarInscripcion(juan);
        InscripcionCompetencia nomina = liga.buscarInscripcion(equipo);
        Posicion arquero = equipo.getDeporte().getPosiciones().get(0);

        assertEquals(EstadoInscripcion.SUSPENDIDA, inscripcion.getEstado());
        assertThrows(IllegalArgumentException.class, () -> nomina.agregarJugadorNomina(juan));
        assertThrows(IllegalArgumentException.class, () -> new InscripcionEquipo(ana, equipo, arquero, 2));
        inscripcion.cumplirPartidoSuspension();

        nomina.agregarJugadorNomina(juan);
        assertTrue(nomina.estaEnNomina(juan));
        assertThrows(IllegalArgumentException.class, () -> nomina.agregarJugadorNomina(juan));
        assertTrue(inscripcion.estaActiva());
    }

    @Test
    void unaInscripcionEnCompetenciaSoloSeReactivaSiElEquipoEstaHabilitado() {
        InscripcionCompetencia inscripcion = liga.buscarInscripcion(equipo);
        inscripcion.suspender();
        equipo.desactivar();
        assertThrows(IllegalStateException.class, inscripcion::reactivar);
        equipo.activar();
        InscripcionEquipo jugador = equipo.buscarInscripcion(ana);
        jugador.suspender();
        assertThrows(IllegalStateException.class, inscripcion::reactivar);
        jugador.reactivar();

        inscripcion.reactivar();
        assertTrue(inscripcion.estaActiva());
        inscripcion.retirar();
        assertThrows(IllegalStateException.class, inscripcion::reactivar);
        assertThrows(IllegalStateException.class, inscripcion::suspender);
    }

    @Test
    void unaNominaSuspendidaNoPierdeSuIdentidadAlRecargar() throws Exception {
        InscripcionCompetencia inscripcion = liga.buscarInscripcion(equipo);
        inscripcion.agregarJugadorNomina(ana);
        inscripcion.suspender();
        PersistenciaClub persistencia = new PersistenciaClub(temporal);
        persistencia.guardar(club);
        ClubDeportivo restaurado = new ClubDeportivo();
        persistencia.cargar(restaurado);

        InscripcionCompetencia recuperada = restaurado.getCompetencias().get(0)
                .buscarInscripcion(restaurado.buscarEquipo(equipo.getNombre()));
        assertEquals(EstadoInscripcion.SUSPENDIDA, recuperada.getEstado());
        assertSame(restaurado.buscarUsuario("S-001"), recuperada.getNomina().get(0));
        assertEquals(inscripcion.getFechaInscripcion(), recuperada.getFechaInscripcion());
    }

    @Test
    void unSocioSuspendidoEnAcademiaNoPuedeInscribirseOtraVezHastaRetirarse() {
        DeporteIndividual tenis = club.buscarDeporteIndividual("Tenis");
        InscripcionAcademia inscripcion = club.consultarAcademiasDe(ana).get(0);
        inscripcion.suspender();

        assertThrows(IllegalArgumentException.class, () -> new InscripcionAcademia(ana, tenis, Nivel.AVANZADO));
        assertFalse(inscripcion.estaActiva());
        inscripcion.reactivar();
        inscripcion.cambiarNivel(Nivel.AVANZADO);
        assertTrue(inscripcion.estaActiva());
        assertEquals(Nivel.AVANZADO, inscripcion.getNivel());
        assertThrows(IllegalArgumentException.class, () -> inscripcion.sumarPuntaje(-1));
        inscripcion.retirar();
        assertThrows(IllegalStateException.class, inscripcion::reactivar);
        assertThrows(IllegalStateException.class, inscripcion::suspender);
        InscripcionAcademia nueva = club.inscribirSocioEnAcademia(ana, tenis, Nivel.PRINCIPIANTE);
        assertEquals(0, nueva.getPuntajeRanking(), 0.001);
        assertEquals(LocalDate.now(), nueva.getFechaInscripcion());
    }
}
