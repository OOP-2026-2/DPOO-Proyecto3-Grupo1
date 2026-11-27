package consola;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import clubdeportivo.ClubDeportivo;
import utilidades.persistencia.PersistenciaClub;

class AccesoConPersistenciaTest {
    @TempDir Path carpeta;

    @Test
    void siFallaLaCargaNoSeAbreElMenuNiSeSobrescribenArchivos() throws Exception {
        Path socios = carpeta.resolve("socios.txt");
        Path productos = carpeta.resolve("productos.txt");
        byte[] sociosCorruptos = "S1;Ana;fecha-invalida;ana;clave;0".getBytes(StandardCharsets.UTF_8);
        byte[] productosValidos = "ARTICULO;Banda;10000.0;Accesorios".getBytes(StandardCharsets.UTF_8);
        Files.write(socios, sociosCorruptos);
        Files.write(productos, productosValidos);

        String salida = ejecutar(new MainAdministrador(new PersistenciaClub(carpeta)), "");

        assertTrue(salida.contains("No fue posible cargar los datos"));
        assertFalse(salida.contains("CONSOLA DEL ADMINISTRADOR"));
        assertArrayEquals(sociosCorruptos, Files.readAllBytes(socios));
        assertArrayEquals(productosValidos, Files.readAllBytes(productos));
    }

    @ParameterizedTest
    @CsvSource({
        "administrador,ana,ana123,administrador",
        "empleado,admin,admin123,empleado autorizado",
        "participante,carlos,carlos123,participante autorizado",
        "participante,ana,incorrecta,participante autorizado"
    })
    void elAccesoIncorrectoNoAbreLaConsolaNiGuarda(String rol, String usuario,
            String contrasena, String mensaje) throws Exception {
        PersistenciaClub persistencia = datosTemporales();
        String archivo = "socios.txt";
        byte[] antes = Files.readAllBytes(carpeta.resolve(archivo));
        MainBase inicio = rol.equals("administrador") ? new MainAdministrador(persistencia)
                : rol.equals("empleado") ? new MainEmpleado(persistencia) : new MainParticipante(persistencia);

        String salida = ejecutar(inicio, usuario + "\n" + contrasena + "\n");

        assertTrue(salida.contains("Las credenciales no corresponden a un " + mensaje));
        assertFalse(salida.contains("Datos guardados correctamente"));
        assertArrayEquals(antes, Files.readAllBytes(carpeta.resolve(archivo)));
    }

    @Test
    void unAdministradorNuevoSePuedeAutenticarLuegoDeReabrirElClub() throws Exception {
        PersistenciaClub persistencia = new PersistenciaClub(carpeta);
        String salida = ejecutar(new MainAdministrador(persistencia),
                "A1\nPrimer administrador\n1985-01-01\nadmin\nclave\nadmin\nclave\n0\n");

        assertTrue(salida.contains("CONSOLA DEL ADMINISTRADOR"));
        ClubDeportivo restaurado = new ClubDeportivo();
        persistencia.cargar(restaurado);
        assertEquals("A1", restaurado.autenticar("admin", "clave").getId());
    }

    @Test
    void conElRolCorrectoSeAbreElMenuDelEmpleadoYDelParticipante() throws Exception {
        PersistenciaClub persistencia = datosTemporales();
        assertTrue(ejecutar(new MainEmpleado(persistencia), "carlos\ncarlos123\n0\n")
                .contains("CONSOLA DEL EMPLEADO"));
        assertTrue(ejecutar(new MainParticipante(persistencia), "ana\nana123\n0\n")
                .contains("CONSOLA DEL PARTICIPANTE"));
    }

    private PersistenciaClub datosTemporales() throws Exception {
        ClubDeportivo club = new ClubDeportivo();
        new PersistenciaClub(Paths.get("datos_ejemplo")).cargar(club);
        PersistenciaClub persistencia = new PersistenciaClub(carpeta);
        persistencia.guardar(club);
        return persistencia;
    }

    private String ejecutar(MainBase main, String entradas) throws Exception {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (Scanner lector = new Scanner(entradas); PrintStream captura = new PrintStream(salida, true, "UTF-8")) {
            new InputHandler(lector);
            System.setOut(captura);
            main.ejecutar();
        } finally {
            System.setOut(original);
        }
        return salida.toString("UTF-8");
    }
}
