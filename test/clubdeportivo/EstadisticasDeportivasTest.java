package clubdeportivo;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import clubdeportivo.deportes.DeporteIndividual;
import clubdeportivo.deportes.Modalidad;
import clubdeportivo.deportes.Nivel;
import clubdeportivo.partidos.PartidoPractica;
import clubdeportivo.partidos.estadisticas.EstadisticaJugador;
import clubdeportivo.partidos.estadisticas.EstadisticaTenisMesa;
import clubdeportivo.partidos.estadisticas.EstadisticaTenisPadel;
import clubdeportivo.partidos.estadisticas.EstadisticaVoleibol;
import usuarios.tipos.Socio;

class EstadisticasDeportivasTest {
    private final ClubDeportivo club = new ClubDeportivo();
    private final LocalDate nacimiento = LocalDate.of(2000, 1, 1);
    private final Socio jugador = new Socio("S1", "Jugador", nacimiento, "jugador1", "clave");
    private final Socio rival = new Socio("S2", "Rival", nacimiento, "jugador2", "clave");

    @Test
    void tenisDeMesaConservaSoloLosPuntosPositivosYVinculaLaEstadisticaAlJugador() {
        PartidoPractica partido = prepararPractica("Tenis de mesa");
        EstadisticaTenisMesa estadistica = (EstadisticaTenisMesa)
                EstadisticaJugador.crearPara("Tenis de mesa", jugador, partido);
        estadistica.agregarPuntos(11);
        estadistica.agregarPuntos(-2);
        estadistica.agregarPuntos(11);
        estadistica.registrarSetGanado();
        estadistica.registrarSetGanado();

        partido.agregarEstadistica(estadistica);

        assertAll(
                () -> assertEquals(22, estadistica.getPuntosTotales()),
                () -> assertEquals(2, estadistica.getSetsGanados()),
                () -> assertSame(estadistica, partido.buscarEstadistica(jugador)));
    }

    @Test
    void padelDistingueSetsJuegosAcesYErroresEnElResultado() {
        PartidoPractica partido = prepararPractica("Pádel");
        EstadisticaTenisPadel estadistica = (EstadisticaTenisPadel)
                EstadisticaJugador.crearPara("Pádel", jugador, partido);
        estadistica.registrarSetGanado();
        for (int juego = 0; juego < 6; juego++) {
            estadistica.registrarGameGanado();
        }
        estadistica.registrarAce();
        estadistica.registrarAce();
        estadistica.registrarErrorNoForzado();

        partido.agregarEstadistica(estadistica);

        assertAll(
                () -> assertEquals(1, estadistica.getSetsGanados()),
                () -> assertEquals(6, estadistica.getGamesGanados()),
                () -> assertEquals(2, estadistica.getAces()),
                () -> assertEquals(1, estadistica.getErroresNoForzados()),
                () -> assertSame(estadistica, partido.buscarEstadistica(jugador)));
    }

    @Test
    void laEstadisticaDeVoleibolNoSePuedeMezclarConUnaPracticaIndividual() {
        PartidoPractica partido = prepararPractica("Tenis");
        EstadisticaVoleibol estadistica = (EstadisticaVoleibol)
                EstadisticaJugador.crearPara("Voleibol", jugador, partido);
        estadistica.registrarAce();
        estadistica.registrarAce();
        estadistica.registrarBloqueo();

        assertAll(
                () -> assertEquals(2, estadistica.getAces()),
                () -> assertEquals(1, estadistica.getBloqueos()),
                () -> assertThrows(IllegalArgumentException.class, () -> partido.agregarEstadistica(estadistica)),
                () -> assertEquals(0, partido.getEstadisticas().size()));
    }

    private PartidoPractica prepararPractica(String nombreDeporte) {
        DeporteIndividual deporte = new DeporteIndividual(nombreDeporte, 4);
        club.registrarDeporteIndividual(deporte);
        club.registrarUsuario(jugador);
        club.registrarUsuario(rival);
        club.inscribirSocioEnAcademia(jugador, deporte, Nivel.PRINCIPIANTE);
        club.inscribirSocioEnAcademia(rival, deporte, Nivel.PRINCIPIANTE);
        PartidoPractica partido = new PartidoPractica(LocalDate.now().plusDays(1), deporte, Modalidad.SENCILLOS);
        partido.agregarParticipante(jugador);
        partido.agregarParticipante(rival);
        club.registrarPartido(partido);
        club.registrarResultadoPartido(partido, "2-0", null);
        return partido;
    }
}
