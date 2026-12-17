package exodus.aplicacion;

import exodus.dominio.Producto;
import exodus.dominio.MovimientoRegistrado;
import exodus.dominio.RangoFechas;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class ServicioReportes {
    private final ServicioProductos productos;
    private final ServicioMovimientos movimientos;

    public ServicioReportes(ServicioProductos productos, ServicioMovimientos movimientos) {
        this.productos = productos;
        this.movimientos = movimientos;
    }

    private List<String[]> obtenerDatos(String tipo, RangoFechas rango) throws SQLException {
        List<String[]> datos = new ArrayList<>();

        switch (tipo) {
            case "inventario", "agotados" -> {
                datos.add(new String[]{"Código", "Producto", "Precio", "Stock", "Stock mínimo"});

                for (Producto producto : productos.listarProductos(rango)) {
                    if (tipo.equals("agotados") && producto.obtenerStockActual() != 0) {
                        continue;
                    }

                    datos.add(new String[]{
                        producto.obtenerCodigo(),
                        producto.obtenerNombre(),
                        producto.obtenerPrecio().toPlainString(),
                        String.valueOf(producto.obtenerStockActual()),
                        String.valueOf(producto.obtenerStockMinimo())
                    });
                }
            }

            case "movimientos" -> {
                datos.add(new String[]{"Código", "Producto", "Tipo", "Cantidad",
                    "Fecha", "Usuario", "Motivo", "Proveedor"});

                DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

                for (MovimientoRegistrado movimiento : movimientos.listarMovimientos(rango)) {
                    datos.add(new String[]{
                        movimiento.codigo(),
                        movimiento.producto(),
                        movimiento.tipo(),
                        String.valueOf(movimiento.cantidad()),
                        movimiento.fecha().format(formato),
                        movimiento.usuario(),
                        movimiento.motivo(),
                        movimiento.proveedor()
                    });
                }
            }

            default -> throw new IllegalArgumentException("Tipo de reporte no válido.");
        }

        return datos;
    }

    public byte[] generarExcel(String tipo) throws SQLException, IOException {
        return generarExcel(tipo, new RangoFechas(null, null));
    }

    public byte[] generarExcel(String tipo, RangoFechas rango) throws SQLException, IOException {
        List<String[]> datos = obtenerDatos(tipo, rango);

        try (var libro = new XSSFWorkbook();
             var salida = new ByteArrayOutputStream()) {

            var hoja = libro.createSheet(tipo);

            var formatoPrecio = libro.createCellStyle();
            formatoPrecio.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));

            for (int i = 0; i < datos.size(); i++) {
                var fila = hoja.createRow(i);
                String[] valores = datos.get(i);

                for (int j = 0; j < valores.length; j++) {
                    var celda = fila.createCell(j);

                    // Los precios y cantidades se guardan como números en Excel.
                    boolean numerico = i > 0 && (
                            (tipo.equals("movimientos") && j == 3)
                            || (!tipo.equals("movimientos") && j >= 2));

                    if (numerico) {
                        celda.setCellValue(Double.parseDouble(valores[j]));

                        if (!tipo.equals("movimientos") && j == 2) {
                            celda.setCellStyle(formatoPrecio);
                        }
                    } else {
                        celda.setCellValue(valores[j] == null ? "" : valores[j]);
                    }
                }
            }

            for (int i = 0; i < datos.getFirst().length; i++) {
                hoja.autoSizeColumn(i);
                hoja.setColumnWidth(i,
                        Math.min(hoja.getColumnWidth(i) + 1024, 255 * 256));
            }

            libro.write(salida);
            return salida.toByteArray();
        }
    }

    public byte[] generarPdf(String tipo) throws SQLException, IOException {
        return generarPdf(tipo, new RangoFechas(null, null));
    }

    public byte[] generarPdf(String tipo, RangoFechas rango) throws SQLException, IOException {
        List<String[]> datos = obtenerDatos(tipo, rango);

        try (var documento = new PDDocument();
             var salida = new ByteArrayOutputStream()) {

            var fuente = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            List<String> lineas = new ArrayList<>();
            lineas.add("EXODUS 1.0 - Reporte de " + tipo);
            lineas.add("");

            String[] encabezados = datos.getFirst();

            if (datos.size() == 1) {
                lineas.add("No hay registros para este reporte.");
            }

            for (int i = 1; i < datos.size(); i++) {
                String[] valores = datos.get(i);

                for (int j = 0; j < encabezados.length; j++) {
                    String texto = encabezados[j] + ": "
                            + (valores[j] == null ? "" : valores[j]);

                    while (texto.length() > 85) {
                        lineas.add(texto.substring(0, 85));
                        texto = texto.substring(85);
                    }

                    lineas.add(texto);
                }

                lineas.add("");
            }

            // Se crea otra página cuando se llena la anterior.
            for (int i = 0; i < lineas.size(); i += 45) {
                PDPage pagina = new PDPage();
                documento.addPage(pagina);

                try (var contenido = new PDPageContentStream(documento, pagina)) {
                    contenido.beginText();
                    contenido.setFont(fuente, 10);
                    contenido.setLeading(15);
                    contenido.newLineAtOffset(40, 740);

                    for (int j = i; j < Math.min(i + 45, lineas.size()); j++) {
                        contenido.showText(lineas.get(j));
                        contenido.newLine();
                    }

                    contenido.endText();
                }
            }

            documento.save(salida);
            return salida.toByteArray();
        }
    }
}