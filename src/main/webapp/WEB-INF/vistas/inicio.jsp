<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="exodus.presentacion.web.Html" %>
<% String titulo = "Inicio"; String ruta = Html.texto(request.getContextPath()); %>
<%@ include file="cabecera.jspf" %>
<h1>Inicio</h1>
<p class="intro">Sesión iniciada correctamente.</p>
<section class="panel">
  <h2>Bienvenido, <%= Html.texto(request.getAttribute("nombreSesion")) %></h2>
  <p>Rol: <%= Html.texto(request.getAttribute("rolSesion")) %></p>
  <p class="note">El acceso a los módulos depende de los permisos de tu cuenta.</p>
</section>
<%@ include file="pie.jspf" %>
