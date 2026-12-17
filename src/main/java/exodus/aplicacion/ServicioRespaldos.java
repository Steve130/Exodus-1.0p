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
    private final Path carpeta;
    private final Path estado;
    private final Path configuracion;
    private volatile String aviso = "Todavía no se ha ejecutado un respaldo automático.";
    public ServicioRespaldos(ConexionMySql conexion) {
        this.conexion = conexion;
        URI url = URI.create(System.getenv("EXODUS_DB_URL").substring(5));
        String base = url.getPath().substring(1);
        if (!"mysql".equals(url.getScheme()) || !base.matches("[a-zA-Z0-9_]+")) {
            throw new IllegalArgumentException("Conexión no válida para respaldos.");
        }
        String destino = UUID.nameUUIDFromBytes((url.getHost() + ":" +
                (url.getPort() == -1 ? 3306 : url.getPort()) + "/" + base)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
        carpeta = Path.of(System.getProperty("user.home"), ".exodus", "respaldos", base + "-" + destino);
        estado = carpeta.resolve("estado-automatico.txt");
        configuracion = carpeta.resolve("frecuencia.txt");
    }

    public String avisoAutomatico() {
        return aviso;
    }

    public synchronized int frecuencia() throws IOException {
        if (!Files.exists(configuracion)) {
            return 7;
        }
        try {
            int dias = Integer.parseInt(Files.readString(configuracion).strip());
            validarFrecuencia(dias);
            return dias;
        } catch (IllegalArgumentException error) {
            throw new IOException("Frecuencia de respaldo no válida.", error);
        }
    }

    private void validarFrecuencia(int dias) {
        if (dias < 1 || dias > 7) {
            throw new IllegalArgumentException("La frecuencia debe estar entre 1 y 7 días.");
        }
    }

    public synchronized void configurarFrecuencia(int dias, long usuario) throws IOException, SQLException {
        validarFrecuencia(dias);
        Files.createDirectories(carpeta);
        Files.writeString(configuracion, String.valueOf(dias));
        registrar("Frecuencia de respaldo configurada: " + dias + " días.", usuario);
    }

    // Se comprueba al iniciar y cada hora según la frecuencia configurada.
    @org.springframework.scheduling.annotation.Scheduled(initialDelay = 10000, fixedDelay = 3600000)
    public synchronized void respaldoAutomatico() {
        try {
            Files.createDirectories(carpeta);
            java.time.Instant ultimo = java.time.Instant.EPOCH;
            if (Files.exists(estado)) {
                var lineas = Files.readAllLines(estado);
                if (!lineas.isEmpty()) ultimo = java.time.Instant.parse(lineas.getFirst());
                if (lineas.size() > 1) aviso = lineas.get(1);
            }
            if (java.time.Instant.now().isBefore(ultimo.plus(java.time.Duration.ofDays(frecuencia())))) return;
            try {
                String nombre = crear();
                aviso = "Último respaldo automático correcto: " + nombre;
                ultimo = java.time.Instant.now();
            } catch (IOException error) {
                aviso = "Falló el respaldo automático. Revise MySQL y el destino de las copias. " + LocalDateTime.now();
                System.err.println(aviso);
            }
            Files.writeString(estado, ultimo + System.lineSeparator() + aviso);
        } catch (IOException | RuntimeException error) {
            aviso = "No se pudo consultar o guardar el estado del respaldo automático. Revise el destino.";
            System.err.println(aviso);
        }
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
