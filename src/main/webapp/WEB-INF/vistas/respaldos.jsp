<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,exodus.presentacion.web.Html" %>
<% String titulo = "Respaldos"; String ruta = Html.texto(request.getContextPath());
   List<String> respaldos = (List<String>) request.getAttribute("respaldos"); %>
<%@ include file="cabecera.jspf" %>
<h1>Respaldos</h1>
<p class="intro">Genera y descarga copias de seguridad de la base de datos.</p>
<% if (request.getAttribute("mensaje") != null) { %>
<div class="alert alert-success" role="status">
  <%= Html.texto(request.getAttribute("mensaje")) %>
</div>
<% } %>
<section class="panel mb-3">
  <h2>Respaldo automático</h2>
  <form method="post" action="<%= ruta %>/respaldos" class="mb-3">
    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
    <label for="frecuencia">Frecuencia (días)</label>
    <input class="form-control mb-2" id="frecuencia" name="frecuencia" type="number" min="1" max="7" step="1" required value="<%= Html.texto(request.getAttribute("frecuencia")) %>">
    <button class="btn btn-primary" name="accion" value="configurar">Guardar frecuencia</button>
  </form>
  <p role="status"><%= Html.texto(request.getAttribute("avisoAutomatico")) %></p>
  <p class="note">La aplicación debe estar en ejecución. Si estuvo apagada, comprueba el respaldo pendiente al iniciar.</p>
</section>
<section class="panel mb-3">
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
