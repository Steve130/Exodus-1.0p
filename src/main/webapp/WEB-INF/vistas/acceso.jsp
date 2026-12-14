<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="exodus.presentacion.web.Html" %>
<% String titulo = "Iniciar sesión"; String ruta = Html.texto(request.getContextPath()); %>
<%@ include file="cabecera.jspf" %>
<h1>Iniciar sesión</h1>
<p class="intro">Ingresa tus datos para acceder a Exodus.</p>
<section class="panel form-panel compact">
  <% if (request.getParameter("error") != null) { %>
  <p class="alert alert-warning" role="alert">No se pudo iniciar sesión. Verifica tus datos. Si alcanzaste el límite de intentos, espera 15 minutos.</p>
  <% } else if (request.getParameter("sesion") != null) { %>
  <p class="alert alert-warning" role="alert">Tu sesión ya no está vigente. Inicia sesión nuevamente.</p>
  <% } else if (request.getParameter("salida") != null) { %>
  <p class="alert alert-success" role="status">Sesión cerrada correctamente.</p>
  <% } %>
  <form method="post" action="<%= ruta %>/acceso">
    <%@ include file="csrf.jspf" %>
    <div class="row g-3">
      <div class="col-12">
        <label class="form-label" for="correo">Correo</label>
        <input id="correo" name="correo" class="form-control" type="email" required autocomplete="username" maxlength="120">
      </div>
      <div class="col-12">
        <label class="form-label" for="clave">Contraseña</label>
        <div class="password-field">
          <input id="clave" name="clave" class="form-control" type="password" required autocomplete="current-password">
          <button class="btn btn-outline-light" id="mostrar-clave" type="button" aria-controls="clave" aria-pressed="false" hidden>Mostrar</button>
        </div>
      </div>
    </div>
    <div class="actions"><button class="btn btn-primary w-100" type="submit">Ingresar</button></div>
  </form>
  <p class="note">Si no tienes una cuenta, solicita el acceso al administrador.</p>
</section>
<script src="<%= ruta %>/acceso.js" defer></script>
<%@ include file="pie.jspf" %>
