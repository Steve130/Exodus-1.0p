<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,exodus.dominio.Usuario,exodus.dominio.Rol,exodus.presentacion.web.Html" %>
<%
    String titulo = "Usuarios";
    String ruta = Html.texto(request.getContextPath());
    List<Usuario> usuarios = (List<Usuario>) request.getAttribute("usuarios");
    List<Rol> roles = (List<Rol>) request.getAttribute("roles");
    long actorId = ((Number) request.getAttribute("actorId")).longValue();
    String mensaje = (String) request.getAttribute("mensaje");
%>
<%@ include file="cabecera.jspf" %>
<h1>Usuarios</h1>
<p class="intro">Administra las cuentas y los roles de acceso a Exodus.</p>
<section class="panel inventory-panel">
  <% if (!mensaje.isEmpty()) { %><p class="alert alert-success" role="status"><%= Html.texto(mensaje) %></p><% } %>
  <form method="get" action="<%= ruta %>/usuarios">
    <div class="filters">
      <label class="visually-hidden" for="buscar">Buscar usuario</label>
      <input class="form-control" id="buscar" name="buscar" type="search" maxlength="120" placeholder="Buscar por nombre o correo" value="<%= Html.texto(request.getParameter("buscar")) %>">
      <button class="btn btn-outline-light" type="submit">Buscar</button>
      <a class="btn btn-outline-light" href="<%= ruta %>/usuarios">Limpiar</a>
      <a class="btn btn-primary" href="<%= ruta %>/usuarios?accion=nuevo">Nuevo usuario</a>
    </div>
  </form>
  <div class="table-responsive" tabindex="0" role="region" aria-label="Tabla de usuarios">
    <table class="table align-middle">
      <thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th><th>Estado</th><th>Acciones</th></tr></thead>
      <tbody>
      <% for (Usuario usuario : usuarios) { %>
        <tr>
          <td><%= Html.texto(usuario.nombre()) %></td>
          <td><%= Html.texto(usuario.correo()) %></td>
          <td><%= Html.texto(usuario.rol()) %></td>
          <td><%= usuario.demostracion() ? "Sin acceso" : usuario.activo() ? "Activo" : "Inactivo" %></td>
          <td><div class="d-flex flex-wrap gap-2">
          <% if (usuario.demostracion()) { %>Historial<% } else { %>
            <a class="btn btn-sm btn-outline-light" href="<%= ruta %>/usuarios?accion=editar&amp;id=<%= usuario.id() %>">Editar</a>
            <% if (usuario.id() != actorId) { %>
            <form method="post" action="<%= ruta %>/usuarios" onsubmit="return confirm('¿Cambiar el estado de esta cuenta?');">
              <%@ include file="csrf.jspf" %>
              <input type="hidden" name="id" value="<%= usuario.id() %>">
              <input type="hidden" name="accion" value="<%= usuario.activo() ? "desactivar" : "activar" %>">
              <button class="btn btn-sm <%= usuario.activo() ? "btn-outline-danger" : "btn-outline-light" %>" type="submit"><%= usuario.activo() ? "Desactivar" : "Activar" %></button>
            </form>
            <% } %>
          <% } %>
          </div></td>
        </tr>
      <% } if (usuarios.isEmpty()) { %>
        <tr><td colspan="5" class="empty-state">No se encontraron usuarios.</td></tr>
      <% } %>
      </tbody>
    </table>
  </div>
  <p class="note">Al desactivar una cuenta, se impide su acceso y se conserva su historial.</p>
</section>
<section class="panel mt-3">
  <h2>Roles y permisos</h2>
  <p class="intro">Cada cuenta utiliza los permisos asignados a su rol.</p>
  <div class="row g-3">
  <% for (Rol rol : roles) { %>
    <div class="col-12 col-md-6">
      <div class="border rounded p-3 h-100">
        <h3 class="h6"><%= Html.texto(rol.nombre()) %></h3>
        <ul class="mb-0">
        <% for (String permiso : rol.permisos()) { %><li><%= Html.texto(Html.nombrePermiso(permiso)) %></li><% } %>
        </ul>
      </div>
    </div>
  <% } %>
  </div>
  <p class="note">Los permisos de reportes, bitácora y respaldos se aplicarán a sus respectivos módulos cuando estén disponibles.</p>
</section>
<%@ include file="pie.jspf" %>
