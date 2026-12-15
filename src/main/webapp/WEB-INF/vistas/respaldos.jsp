<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,exodus.presentacion.web.Html" %>
<% String titulo = "Respaldos"; String ruta = Html.texto(request.getContextPath());
   List<String> respaldos = (List<String>) request.getAttribute("respaldos"); %>
<%@ include file="cabecera.jspf" %>
<h1>Respaldos</h1>
<p class="intro">Genera y descarga copias de seguridad de la base de datos.</p>
<section class="panel">
  <h2>Generar respaldo</h2>
  <form method="post" action="<%= ruta %>/respaldos">
    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
    <button class="btn btn-primary" name="accion" value="generar">Generar respaldo</button>
  </form>
</section>
<section class="panel">
  <h2>Respaldos disponibles</h2>
  <p>La restauración reemplaza los datos actuales. Detén las demás operaciones antes de restaurar. Se genera una copia previa.</p>
  <% for (String nombre : respaldos) { %>
  <div class="mb-3">
    <a href="<%= ruta %>/respaldos/descargar?nombre=<%= Html.texto(nombre) %>"><%= Html.texto(nombre) %></a>
    <form method="post" action="<%= ruta %>/respaldos" class="mt-2">
      <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
      <input type="hidden" name="nombre" value="<%= Html.texto(nombre) %>">
      <label>Escribe RESTAURAR para confirmar <input class="form-control" name="confirmar" required pattern="RESTAURAR"></label>
      <button class="btn btn-outline-danger" name="accion" value="restaurar">Restaurar</button>
    </form>
  </div>
  <% } if (respaldos.isEmpty()) { %><p>No hay respaldos disponibles.</p><% } %>
</section>
<%@ include file="pie.jspf" %>
