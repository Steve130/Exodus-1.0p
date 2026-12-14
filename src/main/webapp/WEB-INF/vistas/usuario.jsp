<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,exodus.dominio.Usuario,exodus.dominio.Rol,exodus.presentacion.web.Html" %>
<%
    Usuario usuario = (Usuario) request.getAttribute("usuario");
    boolean editar = usuario != null;
    String titulo = editar ? "Editar usuario" : "Registrar usuario";
    String ruta = Html.texto(request.getContextPath());
    List<Rol> roles = (List<Rol>) request.getAttribute("roles");
    long actorId = ((Number) request.getAttribute("actorId")).longValue();
    boolean cuentaPropia = editar && usuario.id() == actorId;
%>
<%@ include file="cabecera.jspf" %>
<h1><%= titulo %></h1>
<p class="intro"><%= editar ? "Modifica los datos de la cuenta." : "Completa los datos y selecciona un rol." %></p>
<section class="panel form-panel">
  <form method="post" action="<%= ruta %>/usuarios">
    <%@ include file="csrf.jspf" %>
    <input type="hidden" name="accion" value="<%= editar ? "actualizar" : "registrar" %>">
    <% if (editar) { %><input type="hidden" name="id" value="<%= usuario.id() %>"><% } %>
    <div class="row g-3">
      <div class="col-md-6">
        <label class="form-label" for="nombre">Nombre</label>
        <input class="form-control" id="nombre" name="nombre" required maxlength="100" value="<%= Html.texto(editar ? usuario.nombre() : "") %>">
      </div>
      <div class="col-md-6">
        <label class="form-label" for="correo">Correo</label>
        <input class="form-control" id="correo" name="correo" type="email" required maxlength="120" autocomplete="off" value="<%= Html.texto(editar ? usuario.correo() : "") %>">
      </div>
      <div class="col-md-6">
        <label class="form-label" for="rol">Rol</label>
        <% if (cuentaPropia) { %>
        <input type="hidden" name="rol" value="<%= usuario.idRol() %>">
        <input class="form-control" id="rol" readonly value="<%= Html.texto(usuario.rol()) %>">
        <% } else { %>
        <select class="form-select" id="rol" name="rol" required>
          <option value="">Seleccionar rol</option>
          <% for (Rol rol : roles) { %>
          <option value="<%= rol.id() %>" <%= editar && usuario.idRol() == rol.id() ? "selected" : "" %>><%= Html.texto(rol.nombre()) %></option>
          <% } %>
        </select>
        <% } %>
      </div>
      <div class="col-md-6">
        <label class="form-label" for="clave"><%= editar ? "Nueva contraseña (opcional)" : "Contraseña" %></label>
        <div class="password-field">
          <input class="form-control" id="clave" name="clave" type="password" minlength="8" maxlength="72" autocomplete="new-password" <%= editar ? "" : "required" %>>
          <button class="btn btn-outline-light" id="mostrar-clave" type="button" aria-controls="clave" aria-pressed="false" hidden>Mostrar</button>
        </div>
        <p class="note">Mínimo 8 caracteres y máximo 72 bytes.<%= editar ? " Déjala vacía para conservar la actual." : "" %></p>
      </div>
    </div>
    <% if (cuentaPropia) { %><p class="note">Si guardas cambios en tu cuenta, tendrás que iniciar sesión nuevamente.</p><% } %>
    <div class="actions">
      <button class="btn btn-primary" type="submit">Guardar</button>
      <a class="btn btn-outline-light" href="<%= ruta %>/usuarios">Cancelar</a>
    </div>
  </form>
</section>
<script src="<%= ruta %>/acceso.js" defer></script>
<%@ include file="pie.jspf" %>
