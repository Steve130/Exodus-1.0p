<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="exodus.presentacion.web.Html" %>
<% String titulo = "Reportes"; String ruta = Html.texto(request.getContextPath()); %>
<%@ include file="cabecera.jspf" %>
<h1>Reportes</h1>
<p class="intro">Genera reportes del inventario en PDF o Excel.</p>
<section class="panel">
  <h2>Generar reporte</h2>
  <form method="get" action="<%= ruta %>/reportes/descargar">
    <div class="mb-3">
      <label class="form-label" for="tipo">Tipo de reporte</label>
      <select class="form-select" id="tipo" name="tipo">
        <option value="inventario">Inventario</option>
        <option value="movimientos">Movimientos</option>
        <option value="agotados">Productos agotados</option>
      </select>
    </div>
    <div class="mb-3">
      <label class="form-label" for="formato">Formato</label>
      <select class="form-select" id="formato" name="formato">
        <option value="pdf">PDF</option>
        <option value="excel">Excel</option>
      </select>
    </div>
      <div><label class="form-label" for="desde">Desde</label>
        <input class="form-control" type="date" id="desde" name="desde" value="<%= Html.texto(request.getParameter("desde")) %>"></div>
      <div><label class="form-label" for="hasta">Hasta</label>
        <input class="form-control" type="date" id="hasta" name="hasta" value="<%= Html.texto(request.getParameter("hasta")) %>"></div>
    <p class="note">En inventario y agotados, el periodo selecciona productos con movimientos y muestra su stock actual.</p>
    <button class="btn btn-primary" type="submit">Descargar reporte</button>
  </form>
</section>
<%@ include file="pie.jspf" %>
