<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="exodus.presentacion.web.Html" %>
<% String titulo = "Aviso"; String ruta = Html.texto(request.getContextPath()); %>
<%@ include file="cabecera.jspf" %>
<h1>Aviso</h1>
<section class="panel">
  <p class="alert alert-warning" role="alert"><%= Html.texto(request.getAttribute("error")) %></p>
  <% if (Boolean.TRUE.equals(request.getAttribute("volverMovimientos"))) { %>
  <a class="btn btn-primary" href="<%= ruta %>/movimientos">Volver a Movimientos</a>
  <% } else if (Boolean.TRUE.equals(request.getAttribute("volverUsuarios"))) { %>
  <a class="btn btn-primary" href="<%= ruta %>/usuarios">Volver a Usuarios</a>
  <% } else { %>
  <a class="btn btn-primary" href="<%= ruta %>/">Volver al inicio</a>
  <% } %>
</section>
<%@ include file="pie.jspf" %>
