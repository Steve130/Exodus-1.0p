<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,exodus.dominio.Producto,exodus.presentacion.web.Html" %>
<%
    String titulo = "Inventario";
    String ruta = Html.texto(request.getContextPath());
    List<Producto> productos = (List<Producto>) request.getAttribute("productos");
    List<String> categorias = (List<String>) request.getAttribute("categorias");
    String mensaje = (String) request.getAttribute("mensaje");
%>
<%@ include file="cabecera.jspf" %>
<h1>Inventario</h1>
<p class="intro">Consulta los productos y revisa sus existencias.</p>
<div class="row g-3 stats">
  <div class="col-12 col-sm-4"><div class="stat"><strong><%= request.getAttribute("total") %></strong><span>Productos</span></div></div>
  <div class="col-12 col-sm-4"><div class="stat"><strong><%= request.getAttribute("unidades") %></strong><span>Unidades en total</span></div></div>
  <div class="col-12 col-sm-4"><div class="stat"><strong><%= request.getAttribute("bajos") %></strong><span>Existencias bajas</span></div></div>
</div>
<% if (((Number) request.getAttribute("bajos")).longValue() > 0) { %>
<p class="alert alert-warning" role="status">Hay productos que necesitan reposición.<% if (request.isUserInRole("CONSULTAR_ALERTAS")) { %> <a class="alert-link" href="<%= ruta %>/alertas">Consultar alertas</a>.<% } %></p>
<% } %>
<section class="panel inventory-panel">
  <% if (!mensaje.isEmpty()) { %><p class="alert alert-success" role="status"><%= Html.texto(mensaje) %></p><% } %>
  <form action="<%= ruta %>/productos" method="get">
    <div class="filters">
      <label class="visually-hidden" for="buscar">Buscar producto</label>
      <input class="form-control" type="search" id="buscar" name="buscar" placeholder="Buscar producto" value="<%= Html.texto(request.getParameter("buscar")) %>">
      <% if (request.isUserInRole("REGISTRAR_PRODUCTOS")) { %><a class="btn btn-primary" href="<%= ruta %>/productos?accion=nuevo">Nuevo producto</a><% } %>
    </div>
    <div class="inventory-filters">
      <div><label class="form-label" for="categoria">Categoría</label>
        <select class="form-select" id="categoria" name="categoria">
          <option value="">Todas las categorías</option>
          <% for (String categoria : categorias) { String id = Html.idCatalogo(categoria); %>
          <option value="<%= Html.texto(id) %>" <%= id.equals(request.getParameter("categoria")) ? "selected" : "" %>><%= Html.texto(Html.nombreCatalogo(categoria)) %></option>
          <% } %>
        </select>
      </div>
      <div><label class="form-label" for="estado">Estado</label>
        <select class="form-select" id="estado" name="estado">
          <option value="">Todos los estados</option>
          <option value="disponible" <%= "disponible".equals(request.getParameter("estado")) ? "selected" : "" %>>Disponible</option>
          <option value="bajo" <%= "bajo".equals(request.getParameter("estado")) ? "selected" : "" %>>Bajo stock</option>
        </select>
      </div>
      <div><label class="form-label" for="desde">Desde</label>
        <input class="form-control" type="date" id="desde" name="desde" value="<%= Html.texto(request.getParameter("desde")) %>"></div>
      <div><label class="form-label" for="hasta">Hasta</label>
        <input class="form-control" type="date" id="hasta" name="hasta" value="<%= Html.texto(request.getParameter("hasta")) %>"></div>
      <div class="d-flex gap-2"><button class="btn btn-outline-light" type="submit">Buscar</button><a class="btn btn-outline-light" href="<%= ruta %>/productos">Limpiar</a></div>
    </div>
  </form>
  <p class="note">Las fechas filtran productos con movimientos en el periodo. Se muestran las existencias actuales.</p>
  <div class="table-responsive" tabindex="0" role="region" aria-label="Tabla de inventario">
    <table class="table align-middle">
      <thead><tr><th>Código</th><th>Producto</th><th>Categoría</th><th>Precio (COP)</th><th>Cantidad</th><th>Estado</th><th>Acciones</th></tr></thead>
      <tbody>
      <% for (Producto producto : productos) { %>
        <tr>
          <td><%= Html.texto(producto.obtenerCodigo()) %></td>
          <td><% if (request.isUserInRole("EDITAR_PRODUCTOS")) { %><a class="product-link" href="<%= ruta %>/productos?accion=editar&amp;id=<%= producto.obtenerIdProducto() %>"><%= Html.texto(producto.obtenerNombre()) %></a><% } else { %><%= Html.texto(producto.obtenerNombre()) %><% } %></td>
          <td><%= Html.texto(Html.nombreCatalogo(categorias, producto.obtenerIdCategoria())) %></td>
          <td><%= producto.obtenerPrecio().toPlainString() %></td>
          <td><%= producto.obtenerStockActual() %></td>
          <td><%= producto.tieneStockBajo() ? "Bajo stock" : "Disponible" %></td>
          <td><div class="d-flex gap-2">
            <% if (request.isUserInRole("EDITAR_PRODUCTOS")) { %><a class="btn btn-sm btn-outline-light" href="<%= ruta %>/productos?accion=editar&amp;id=<%= producto.obtenerIdProducto() %>">Editar</a><% } if (request.isUserInRole("ELIMINAR_PRODUCTOS")) { %>
            <form method="post" action="<%= ruta %>/productos" onsubmit="return confirm('¿Eliminar este producto?');">
              <input type="hidden" name="accion" value="eliminar">
              <input type="hidden" name="id" value="<%= producto.obtenerIdProducto() %>">
              <%@ include file="csrf.jspf" %>
              <button class="btn btn-sm btn-outline-danger" type="submit">Eliminar</button>
            </form>
            <% } if (!request.isUserInRole("EDITAR_PRODUCTOS") && !request.isUserInRole("ELIMINAR_PRODUCTOS")) { %>—<% } %>
          </div></td>
        </tr>
      <% } if (productos.isEmpty()) { %>
        <tr><td colspan="7" class="empty-state">No se encontraron productos.</td></tr>
      <% } %>
      </tbody>
    </table>
  </div>
  <p class="note"><%= productos.size() %> de <%= request.getAttribute("total") %> productos visibles.</p>
</section>
<%@ include file="pie.jspf" %>
