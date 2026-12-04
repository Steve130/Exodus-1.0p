package exodus.presentacion;

import exodus.aplicacion.ServicioProductos;
import exodus.dominio.Producto;
import exodus.infraestructura.ConexionMySql;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Optional;
import java.util.Scanner;

public class MenuInventario {
    private final Scanner entrada = new Scanner(System.in, StandardCharsets.UTF_8);
    private ServicioProductos servicio;

    public static void main(String[] args) {
        new MenuInventario().iniciar();
    }

    private void iniciar() {
        System.out.println("EXODUS 1.0 | Gestión de productos");
        String url = System.getenv().getOrDefault("EXODUS_DB_URL", "jdbc:mysql://localhost:3306/exodus_1_0");
        String usuario = System.getenv("EXODUS_DB_USER");
        String clave = System.getenv("EXODUS_DB_PASSWORD");
        if (usuario == null || clave == null) {
            System.out.println("Configure EXODUS_DB_USER y EXODUS_DB_PASSWORD antes de ejecutar.");
            return;
        }
        servicio = new ServicioProductos(new ConexionMySql(url, usuario, clave));
        try {
            servicio.verificarConexion();
            System.out.println("Conexión JDBC establecida con MySQL.");
        } catch (SQLException error) {
            mostrarError(error);
            return;
        }
        while (true) {
            System.out.println("\n1. Registrar producto\n2. Consultar inventario\n3. Buscar por ID");
            System.out.println("4. Modificar producto\n5. Eliminar producto\n0. Salir");
            try {
                switch (leer("Opción")) {
                    case "1" -> registrar();
                    case "2" -> listar();
                    case "3" -> buscar();
                    case "4" -> actualizar();
                    case "5" -> eliminar();
                    case "0" -> { return; }
                    default -> System.out.println("Opción no válida.");
                }
            } catch (IllegalArgumentException error) {
                System.out.println("Datos no válidos: " + error.getMessage());
            } catch (SQLException error) {
                mostrarError(error);
            }
        }
    }

    private void registrar() throws SQLException {
        Producto producto = leerDatos(0, null);
        long id = servicio.registrarProducto(producto);
        System.out.println("Producto registrado. ID: " + id);
    }

    private void listar() throws SQLException {
        var productos = servicio.listarProductos();
        if (productos.isEmpty()) {
            System.out.println("No hay productos registrados.");
        }
        for (Producto producto : productos) {
            mostrar(producto);
        }
    }

    private void buscar() throws SQLException {
        Optional<Producto> producto = servicio.buscarProducto(leerId());
        if (producto.isPresent()) {
            mostrar(producto.get());
        } else {
            System.out.println("Producto no encontrado.");
        }
    }

    private void actualizar() throws SQLException {
        long id = leerId();
        Optional<Producto> actual = servicio.buscarProducto(id);
        if (actual.isEmpty()) {
            System.out.println("Producto no encontrado.");
            return;
        }
        mostrar(actual.get());
        Producto actualizado = leerDatos(id, actual.get().obtenerStockActual());
        boolean modificado = servicio.actualizarProducto(actualizado);
        System.out.println(modificado ? "Producto actualizado." : "No se actualizó el producto.");
    }

    private void eliminar() throws SQLException {
        long id = leerId();
        Optional<Producto> producto = servicio.buscarProducto(id);
        if (producto.isEmpty()) {
            System.out.println("Producto no encontrado.");
            return;
        }
        mostrar(producto.get());
        if (!leer("¿Eliminar producto? (s/n)").equalsIgnoreCase("s")) {
            System.out.println("Operación cancelada.");
            return;
        }
        System.out.println(servicio.eliminarProducto(id) ? "Producto eliminado." : "No se encontró el producto.");
    }

    private Producto leerDatos(long id, Integer stockExistente) throws SQLException {
        String codigo = leer("Código");
        String nombre = leer("Nombre");
        BigDecimal precio = new BigDecimal(leer("Precio (ej. 4500.00)"));
        int stock = stockExistente == null ? Integer.parseInt(leer("Stock inicial")) : stockExistente;
        int minimo = Integer.parseInt(leer("Stock mínimo"));
        System.out.println("Categorías disponibles: " + servicio.listarCategorias());
        long categoria = Long.parseLong(leer("ID categoría"));
        System.out.println("Proveedores disponibles: " + servicio.listarProveedores());
        long proveedor = Long.parseLong(leer("ID proveedor"));
        return new Producto(id, codigo, nombre, precio, stock, minimo, categoria, proveedor);
    }

    private long leerId() {
        long id = Long.parseLong(leer("ID producto"));
        if (id <= 0) {
            throw new IllegalArgumentException("El ID debe ser mayor que cero.");
        }
        return id;
    }

    private void mostrar(Producto producto) {
        System.out.printf("ID %d | %s | %s | $%s | Stock %d | Mínimo %d | Categoría %d | Proveedor %d%s%n",
                producto.obtenerIdProducto(), producto.obtenerCodigo(), producto.obtenerNombre(),
                producto.obtenerPrecio().toPlainString(), producto.obtenerStockActual(),
                producto.obtenerStockMinimo(), producto.obtenerIdCategoria(), producto.obtenerIdProveedor(),
                producto.tieneStockBajo() ? " | Stock bajo" : "");
    }

    private String leer(String mensaje) {
        System.out.print(mensaje + ": ");
        if (!entrada.hasNextLine()) {
            System.exit(0);
        }
        return entrada.nextLine().strip();
    }

    private void mostrarError(SQLException error) {
        switch (error.getErrorCode()) {
            case 1062 -> System.out.println("Ya existe un producto con ese código.");
            case 1451 -> System.out.println("No se puede eliminar: el producto tiene registros relacionados.");
            case 1452 -> System.out.println("La categoría o el proveedor no existe.");
            default -> System.out.println("Error de base de datos. Revise la conexión o los datos (SQLState "
                    + error.getSQLState() + ").");
        }
    }
}
