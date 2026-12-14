<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,java.time.format.DateTimeFormatter,exodus.dominio.AlertaRegistrada,exodus.presentacion.web.Html" %>
<%
  String titulo = "Alertas";
  String ruta = Html.texto(request.getContextPath());
  List<AlertaRegistrada> alertas = (List<AlertaRegistrada>) request.getAttribute("alertas");
  boolean cerradas = "CERRADA".equals(request.getAttribute("estadoAlertas"));
  DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
%>
<%@ include file="cabecera.jspf" %>
<h1>Alertas</h1>
<p class="intro">Consulta los productos que han llegado a sus existencias mínimas.</p>
<section class="panel">
  <h2>Alertas de inventario</h2>
  <p class="note">Se genera una alerta al llegar al mínimo o quedar por debajo. Se cierra al superar el mínimo.</p>
  <div class="d-flex flex-wrap gap-2 mb-3" role="group" aria-label="Estado de las alertas">
    <a class="btn <%= cerradas ? "btn-outline-light" : "btn-primary" %>" href="<%= ruta %>/alertas" <%= cerradas ? "" : "aria-current='page'" %>>Activas</a>
    <a class="btn <%= cerradas ? "btn-primary" : "btn-outline-light" %>" href="<%= ruta %>/alertas?estado=cerradas" <%= cerradas ? "aria-current='page'" : "" %>>Cerradas</a>
    <% if (request.isUserInRole("REGISTRAR_MOVIMIENTOS")) { %><a class="btn btn-outline-light" href="<%= ruta %>/movimientos">Registrar movimiento</a><% } %>
  </div>
  <div class="table-responsive" tabindex="0" role="region" aria-label="Tabla de alertas">
    <table class="table align-middle">
      <thead>
        <tr><th scope="col">Fecha de alerta</th><th scope="col">Código</th><th scope="col">Producto</th><th scope="col">Stock actual</th><th scope="col">Stock mínimo</th><th scope="col">Estado</th></tr>
      </thead>
      <tbody>
      <% for (AlertaRegistrada alerta : alertas) { %>
        <tr>
          <td><%= alerta.fecha().format(formato) %></td>
          <td><%= Html.texto(alerta.codigo()) %></td>
          <td><% if (request.isUserInRole("EDITAR_PRODUCTOS")) { %><a class="product-link" href="<%= ruta %>/productos?accion=editar&amp;id=<%= alerta.idProducto() %>"><%= Html.texto(alerta.producto()) %></a><% } else { %><%= Html.texto(alerta.producto()) %><% } %></td>
          <td><%= alerta.stockActual() %></td>
          <td><%= alerta.stockMinimo() %></td>
          <td><span class="badge <%= cerradas ? "text-bg-secondary" : "text-bg-warning" %>"><%= cerradas ? "Cerrada" : "Activa" %></span></td>
        </tr>
      <% } if (alertas.isEmpty()) { %>
        <tr><td colspan="6" class="empty-state">No hay alertas <%= cerradas ? "cerradas" : "activas" %>.</td></tr>
      <% } %>
      </tbody>
    </table>
  </div>
  <p class="note"><%= alertas.size() %> <%= alertas.size() == 1 ? "alerta" : "alertas" %>. Las cantidades corresponden al inventario actual.</p>
</section>
<%@ include file="pie.jspf" %>
