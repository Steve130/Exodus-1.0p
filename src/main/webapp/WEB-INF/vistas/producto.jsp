<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,exodus.dominio.Producto,exodus.presentacion.web.Html" %>
<%
    Producto producto = (Producto) request.getAttribute("producto");
    boolean editar = producto != null;
    String titulo = editar ? "Editar producto" : "Registrar producto";
    String ruta = Html.texto(request.getContextPath());
    List<String> categorias = (List<String>) request.getAttribute("categorias");
    List<String> proveedores = (List<String>) request.getAttribute("proveedores");
%>
<%@ include file="cabecera.jspf" %>
<h1><%= titulo %></h1>
<p class="intro"><%= editar ? "Modifica los datos del producto." : "Completa los datos básicos del producto." %></p>
<section class="panel form-panel">
  <% if (categorias.isEmpty() || proveedores.isEmpty()) { %>
  <p class="alert alert-warning">Se necesita al menos una categoría y un proveedor para guardar productos.</p>
  <% } %>
  <form method="post" action="<%= ruta %>/productos">
    <input type="hidden" name="accion" value="<%= editar ? "actualizar" : "registrar" %>">
    <input type="hidden" name="token" value="<%= Html.texto(session.getAttribute("token")) %>">
    <% if (editar) { %><input type="hidden" name="id" value="<%= producto.obtenerIdProducto() %>"><% } %>
    <div class="row g-3">
      <div class="col-12 col-md-6"><label class="form-label" for="codigo">Código</label>
        <input class="form-control" id="codigo" name="codigo" type="text" required maxlength="30" value="<%= editar ? Html.texto(producto.obtenerCodigo()) : "" %>"></div>
      <div class="col-12 col-md-6"><label class="form-label" for="nombre">Nombre</label>
        <input class="form-control" id="nombre" name="nombre" type="text" required maxlength="120" value="<%= editar ? Html.texto(producto.obtenerNombre()) : "" %>"></div>
      <div class="col-12 col-md-6"><label class="form-label" for="categoria">Categoría</label>
        <select class="form-select" id="categoria" name="categoria" required>
          <option value="">Seleccionar categoría</option>
          <% for (String categoria : categorias) { String id = Html.idCatalogo(categoria); %>
          <option value="<%= Html.texto(id) %>" <%= editar && id.equals(Long.toString(producto.obtenerIdCategoria())) ? "selected" : "" %>><%= Html.texto(Html.nombreCatalogo(categoria)) %></option>
          <% } %>
        </select></div>
      <div class="col-12 col-md-6"><label class="form-label" for="proveedor">Proveedor</label>
        <select class="form-select" id="proveedor" name="proveedor" required>
          <option value="">Seleccionar proveedor</option>
          <% for (String proveedor : proveedores) { String id = Html.idCatalogo(proveedor); %>
          <option value="<%= Html.texto(id) %>" <%= editar && id.equals(Long.toString(producto.obtenerIdProveedor())) ? "selected" : "" %>><%= Html.texto(Html.nombreCatalogo(proveedor)) %></option>
          <% } %>
        </select></div>
      <div class="col-12 col-md-6"><label class="form-label" for="precio">Precio (COP)</label>
        <input class="form-control" id="precio" name="precio" type="number" min="0" max="9999999999.99" step="0.01" required value="<%= editar ? producto.obtenerPrecio().toPlainString() : "" %>"></div>
      <div class="col-12 col-md-6"><label class="form-label" for="cantidad"><%= editar ? "Existencias actuales" : "Cantidad inicial" %></label>
        <input class="form-control" id="cantidad" name="cantidad" type="number" min="0" max="2147483647" step="1" required value="<%= editar ? producto.obtenerStockActual() : 0 %>" <%= editar ? "readonly" : "" %>></div>
      <div class="col-12 col-md-6"><label class="form-label" for="minimo">Existencias mínimas</label>
        <input class="form-control" id="minimo" name="minimo" type="number" min="0" max="2147483647" step="1" required value="<%= editar ? producto.obtenerStockMinimo() : 5 %>"></div>
    </div>
    <% if (editar) { %><p class="note mt-3">Las existencias actuales se conservan al editar los datos.</p><% } %>
    <div class="actions">
      <button class="btn btn-primary" type="submit" <%= categorias.isEmpty() || proveedores.isEmpty() ? "disabled" : "" %>><%= editar ? "Guardar cambios" : "Registrar" %></button>
      <button class="btn btn-outline-light" type="reset"><%= editar ? "Restablecer" : "Limpiar" %></button>
      <a class="btn btn-outline-light" href="<%= ruta %>/productos">Cancelar</a>
    </div>
  </form>
</section>
<%@ include file="pie.jspf" %>
