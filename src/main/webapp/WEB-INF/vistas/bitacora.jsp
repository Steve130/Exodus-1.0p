<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,java.time.format.DateTimeFormatter,exodus.dominio.RegistroBitacora,exodus.presentacion.web.Html" %>
<%
  String titulo = "Bitácora";
  String ruta = Html.texto(request.getContextPath());
  List<RegistroBitacora> registros = (List<RegistroBitacora>) request.getAttribute("registros");
  DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
%>
<%@ include file="cabecera.jspf" %>
<h1>Bitácora</h1>
<p class="intro">Consulta el historial de operaciones realizadas en el sistema.</p>
<section class="panel">
  <h2>Registro de operaciones</h2>
  <div class="table-responsive" tabindex="0" role="region" aria-label="Tabla de bitácora">
    <table class="table align-middle">
      <thead><tr><th scope="col">Fecha</th><th scope="col">Usuario</th><th scope="col">Acción</th></tr></thead>
      <tbody>
      <% for (RegistroBitacora registro : registros) { %>
        <tr><td><%= registro.fecha().format(formato) %></td><td><%= Html.texto(registro.usuario()) %></td><td><%= Html.texto(registro.accion()) %></td></tr>
      <% } if (registros.isEmpty()) { %>
        <tr><td colspan="3" class="empty-state">No hay registros en la bitácora.</td></tr>
      <% } %>
      </tbody>
    </table>
  </div>
  <p class="note">Total de registros: <%= registros.size() %></p>
</section>
<%@ include file="pie.jspf" %>
