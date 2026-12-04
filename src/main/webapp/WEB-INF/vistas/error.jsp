<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="exodus.presentacion.web.Html" %>
<% String titulo = "Aviso"; String ruta = Html.texto(request.getContextPath()); %>
<%@ include file="cabecera.jspf" %>
<h1>Aviso</h1>
<section class="panel">
  <p class="alert alert-warning" role="alert"><%= Html.texto(request.getAttribute("error")) %></p>
  <a class="btn btn-primary" href="<%= ruta %>/productos">Volver al inventario</a>
</section>
<%@ include file="pie.jspf" %>
