<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,java.time.format.DateTimeFormatter,exodus.dominio.Producto,exodus.dominio.MovimientoRegistrado,exodus.presentacion.web.Html" %>
<%
    String titulo = "Movimientos";
    String ruta = Html.texto(request.getContextPath());
    List<Producto> productos = (List<Producto>) request.getAttribute("productos");
    List<MovimientoRegistrado> movimientos = (List<MovimientoRegistrado>) request.getAttribute("movimientos");
    String mensaje = (String) request.getAttribute("mensaje");
    DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
%>
<%@ include file="cabecera.jspf" %>
<h1>Movimientos</h1>
<p class="intro">Registra las entradas y salidas de productos y consulta su historial.</p>
<section class="panel mb-3" aria-labelledby="registro-movimiento">
  <h2 id="registro-movimiento">Registrar movimiento</h2>
  <% if (!mensaje.isEmpty()) { %><p class="alert alert-success" role="status"><%= Html.texto(mensaje) %></p><% } %>
  <p class="note mt-0 mb-3">El movimiento se registra con el usuario de la sesión actual.</p>
  <% if (productos.isEmpty()) { %>
  <p>No hay productos registrados. <a href="<%= ruta %>/productos?accion=nuevo">Registrar un producto</a>.</p>
  <% } else { %>
  <form method="post" action="<%= ruta %>/movimientos">
    <%@ include file="csrf.jspf" %>
    <div class="row g-3">
      <div class="col-12 col-md-6">
        <label class="form-label" for="producto">Producto</label>
        <select class="form-select" name="producto" id="producto" aria-describedby="stock-disponible" required>
          <option value="">Seleccionar producto</option>
          <% for (Producto producto : productos) { %>
          <option value="<%= producto.obtenerIdProducto() %>" data-stock="<%= producto.obtenerStockActual() %>"><%= Html.texto(producto.obtenerCodigo()) %> - <%= Html.texto(producto.obtenerNombre()) %> (<%= producto.obtenerStockActual() %> unidades)</option>
          <% } %>
        </select>
        <p class="note mt-1" id="stock-disponible" aria-live="polite">Selecciona un producto para consultar sus existencias.</p>
      </div>
      <div class="col-12 col-sm-6 col-md-3">
        <label class="form-label" for="tipo">Tipo de movimiento</label>
        <select class="form-select" name="tipo" id="tipo" required>
          <option value="ENTRADA">Entrada</option>
          <option value="SALIDA">Salida</option>
        </select>
      </div>
      <div class="col-12 col-sm-6 col-md-3">
        <label class="form-label" for="cantidad">Cantidad</label>
        <input class="form-control" type="number" name="cantidad" id="cantidad" min="1" max="2147483647" step="1" required>
      </div>
      <div class="col-12 col-md-6" id="campo-motivo">
        <label class="form-label" for="motivo">Motivo de salida</label>
        <select class="form-select" name="motivo" id="motivo" aria-describedby="ayuda-motivo">
          <option value="">Seleccionar motivo</option>
          <option value="Venta">Venta</option>
          <option value="Devolución">Devolución</option>
          <option value="Ajuste">Ajuste</option>
        </select>
        <p class="note mt-1" id="ayuda-motivo">Obligatorio para las salidas.</p>
      </div>
      <div class="col-12 col-md-6" id="ayuda-entrada">
        <label class="form-label" for="fecha">Fecha de entrada</label>
        <input class="form-control" type="date" id="fecha" name="fecha" value="<%= java.time.LocalDate.now() %>" max="<%= java.time.LocalDate.now() %>">
        <label class="form-label" for="proveedor">Proveedor de entrada</label>
        <select class="form-select" id="proveedor" name="proveedor">
          <option value="">Seleccionar proveedor</option>
          <% for (String proveedor : (List<String>) request.getAttribute("proveedores")) { %>
          <option value="<%= Html.texto(Html.idCatalogo(proveedor)) %>"><%= Html.texto(Html.nombreCatalogo(proveedor)) %></option>
          <% } %>
        </select>
      </div>
    </div>
    <div class="actions">
      <button class="btn btn-primary" type="submit">Registrar movimiento</button>
      <a class="btn btn-outline-light" href="<%= ruta %>/productos">Consultar inventario</a>
    </div>
  </form>
  <script src="<%= ruta %>/movimientos.js" defer></script>
  <% } %>
</section>
<section class="panel" aria-labelledby="historial">
  <h2 id="historial">Historial de movimientos</h2>
  <div class="table-responsive" tabindex="0" role="region" aria-label="Historial de movimientos">
    <table class="table align-middle">
      <thead><tr><th>Fecha</th><th>Producto</th><th>Tipo</th><th>Cantidad</th><th>Motivo</th><th>Proveedor</th><th>Usuario</th></tr></thead>
      <tbody>
      <% for (MovimientoRegistrado movimiento : movimientos) { %>
        <tr>
          <td><%= movimiento.fecha().format(formato) %></td>
          <td><%= Html.texto(movimiento.codigo()) %> - <%= Html.texto(movimiento.producto()) %></td>
          <td><%= "ENTRADA".equals(movimiento.tipo()) ? "Entrada" : "Salida" %></td>
          <td><%= movimiento.cantidad() %></td>
          <td><%= movimiento.motivo() == null ? "—" : Html.texto(movimiento.motivo()) %></td>
          <td><%= movimiento.proveedor() == null ? "—" : Html.texto(movimiento.proveedor()) %></td>
          <td><%= Html.texto(movimiento.usuario()) %></td>
        </tr>
      <% } if (movimientos.isEmpty()) { %>
        <tr><td colspan="7" class="empty-state">No hay movimientos registrados.</td></tr>
      <% } %>
      </tbody>
    </table>
  </div>
  <p class="note">Se muestran los últimos 100 movimientos, del más reciente al más antiguo.</p>
</section>
<%@ include file="pie.jspf" %>
