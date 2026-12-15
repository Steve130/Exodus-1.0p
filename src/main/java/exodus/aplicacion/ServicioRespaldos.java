package exodus.aplicacion;

import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.BitacoraDao;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

@Service
public class ServicioRespaldos {
    private final ConexionMySql conexion;
    private final Path carpeta = Path.of(System.getProperty("user.home"), ".exodus", "respaldos");
    public ServicioRespaldos(ConexionMySql conexion) {
        this.conexion = conexion;
    }

    public List<String> listar() throws IOException {
        Files.createDirectories(carpeta);
        try (var archivos = Files.list(carpeta)) {
            return archivos.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                    .map(p -> p.getFileName().toString()).filter(this::nombreValido)
                    .sorted(Comparator.reverseOrder()).toList();
        }
    }

    private boolean nombreValido(String nombre) {
        return nombre != null && nombre.matches("respaldo-[0-9]{8}-[0-9]{6}-[a-f0-9-]{36}\\.sql");
    }

    public Path archivo(String nombre) throws IOException {
        if (!nombreValido(nombre)) {
            throw new IOException("Nombre inválido.");
        }
        Path archivo = carpeta.resolve(nombre);
        if (!Files.isRegularFile(archivo, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Respaldo inexistente.");
        }
        return archivo;
    }

    private String ejecutable(String nombre) throws IOException {
        boolean windows = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
        String archivo = nombre + (windows ? ".exe" : "");
        for (String ruta : System.getenv().getOrDefault("PATH", "").split(java.io.File.pathSeparator)) {
            if (ruta.isBlank()) continue;
            Path candidato = Path.of(ruta.replace("\"", ""), archivo);
            if (Files.isRegularFile(candidato) && Files.isExecutable(candidato)) {
                return candidato.toAbsolutePath().toString();
            }
        }
        if (windows) {
            Path candidato = Path.of(System.getenv().getOrDefault("ProgramFiles", "C:\\Program Files"), "MySQL", "MySQL Server 8.0", "bin", archivo);
            if (Files.isRegularFile(candidato)) {
                return candidato.toString();
            }
        }
        throw new IOException("No se encontró " + archivo);
    }

    private void ejecutar(boolean respaldo, Path archivo) throws IOException {
        URI url = URI.create(System.getenv("EXODUS_DB_URL").substring(5));
        String base = url.getPath().substring(1);
        if (!"mysql".equals(url.getScheme()) || !base.matches("[a-zA-Z0-9_]+")) {
            throw new IOException("Conexión no válida.");
        }
        var comando = new ArrayList<>(List.of(ejecutable(respaldo ? "mysqldump" : "mysql"), "--host=" + url.getHost(),
                "--port=" + (url.getPort() == -1 ? 3306 : url.getPort()), "--user=" + System.getenv("EXODUS_DB_USER"),
                "--default-character-set=utf8mb4"));
        if (respaldo) {
            comando.addAll(List.of("--single-transaction", "--no-tablespaces", "--set-gtid-purged=OFF", "--column-statistics=0", "--result-file=" + archivo.toAbsolutePath()));
        }
        comando.add(base);
        var proceso = new ProcessBuilder(comando);
        proceso.environment().put("MYSQL_PWD", System.getenv("EXODUS_DB_PASSWORD"));
        proceso.redirectError(ProcessBuilder.Redirect.INHERIT);
        proceso.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        if (!respaldo) {
            proceso.redirectInput(archivo.toFile());
        }
        Process iniciado = proceso.start();
        try {
            if (!iniciado.waitFor(120, TimeUnit.SECONDS)) {
                iniciado.destroyForcibly();
                throw new IOException("Tiempo de espera agotado.");
            }
            if (iniciado.exitValue() != 0) {
                throw new IOException("MySQL no completó la operación. Código: " + iniciado.exitValue());
            }
        } catch (InterruptedException error) {
            iniciado.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException(error);
        }
    }

    private String crear() throws IOException {
        Files.createDirectories(carpeta);
        String nombre = "respaldo-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + "-" + UUID.randomUUID() + ".sql";
        Path temporal = Files.createTempFile(carpeta, "exodus-", ".tmp");
        try {
            ejecutar(true, temporal);
            if (Files.size(temporal) == 0) {
                throw new IOException("Respaldo vacío.");
            }
            Files.move(temporal, carpeta.resolve(nombre));
            return nombre;
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    private void registrar(String accion, long usuario) throws SQLException {
        try (var base = conexion.abrir()) {
            new BitacoraDao().registrar(base, accion, usuario);
        }
    }

    public synchronized String generar(long usuario) throws IOException, SQLException {
        try {
            String nombre = crear();
            registrar("Respaldo generado.", usuario);
            return nombre;
        } catch (IOException | SQLException error) {
            System.err.println("Error al generar respaldo: " + error.getClass().getSimpleName() + ": " + error.getMessage());
            throw error;
        }
    }

    public synchronized void restaurar(String nombre, long usuario) throws IOException, SQLException {
        Path origen = archivo(nombre);
        String previo = crear();
        registrar("Respaldo previo a restauración generado.", usuario);
        // El respaldo previo queda disponible si MySQL interrumpe la restauración.
        ejecutar(false, origen);
        registrar("Base de datos restaurada.", usuario);
    }
}
