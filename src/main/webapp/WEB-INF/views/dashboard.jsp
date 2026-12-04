<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.svir.jee.model.DashboardResumen" %>
<%@ page import="com.svir.jee.model.Pedido" %>
<%
    request.setAttribute("tituloPagina", "Dashboard");
    request.setAttribute("paginaActiva", "dashboard");
    DashboardResumen resumen = (DashboardResumen) request.getAttribute("resumen");
%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<%
    // Las tarjetas son enlaces solo si el rol puede entrar a la pantalla de destino.
    boolean verPedidos = esAdmin || esVentas;
    boolean verProductos = esAdmin || esVentas;
    boolean verIngredientes = esAdmin || esCocina;
    String pedidosUrl = ctx + "/app/pedidos?filtro=";
%>

<div class="row g-3 mb-4">
    <div class="col-md-3">
        <% if (verPedidos) { %><a class="stat-link" href="<%= pedidosUrl + "hoy" %>"><% } %>
        <div class="stat-card">
            <div class="text-muted small">Ventas de hoy</div>
            <div class="stat-value">S/ <%= resumen.getVentasHoy() %></div>
        </div>
        <% if (verPedidos) { %></a><% } %>
    </div>
    <div class="col-md-3">
        <% if (verPedidos) { %><a class="stat-link" href="<%= pedidosUrl + "mes" %>"><% } %>
        <div class="stat-card">
            <div class="text-muted small">Ventas del mes</div>
            <div class="stat-value">S/ <%= resumen.getVentasMes() %></div>
        </div>
        <% if (verPedidos) { %></a><% } %>
    </div>
    <div class="col-md-3">
        <% if (verPedidos) { %><a class="stat-link" href="<%= pedidosUrl + "hoy" %>"><% } %>
        <div class="stat-card">
            <div class="text-muted small">Pedidos de hoy</div>
            <div class="stat-value"><%= resumen.getPedidosHoy() %></div>
        </div>
        <% if (verPedidos) { %></a><% } %>
    </div>
    <div class="col-md-3">
        <% if (verPedidos) { %><a class="stat-link" href="<%= pedidosUrl + "pendientes" %>"><% } %>
        <div class="stat-card">
            <div class="text-muted small">Pedidos pendientes / en preparación</div>
            <div class="stat-value"><%= resumen.getPedidosPendientes() + resumen.getPedidosPreparacion() %></div>
        </div>
        <% if (verPedidos) { %></a><% } %>
    </div>
</div>

<div class="row g-3 mb-4">
    <div class="col-md-3">
        <% if (verProductos) { %><a class="stat-link" href="<%= ctx + "/app/productos?filtro=stockbajo" %>"><% } %>
        <div class="stat-card <%= resumen.getProductosStockBajo() > 0 ? "stock-bajo" : "" %>">
            <div class="text-muted small">Productos con stock bajo</div>
            <div class="stat-value"><%= resumen.getProductosStockBajo() %> / <%= resumen.getTotalProductos() %></div>
        </div>
        <% if (verProductos) { %></a><% } %>
    </div>
    <div class="col-md-3">
        <% if (verIngredientes) { %><a class="stat-link" href="<%= ctx + "/app/ingredientes?filtro=stockbajo" %>"><% } %>
        <div class="stat-card <%= resumen.getIngredientesStockBajo() > 0 ? "stock-bajo" : "" %>">
            <div class="text-muted small">Ingredientes con stock bajo</div>
            <div class="stat-value"><%= resumen.getIngredientesStockBajo() %> / <%= resumen.getTotalIngredientes() %></div>
        </div>
        <% if (verIngredientes) { %></a><% } %>
    </div>
    <div class="col-md-3">
        <% if (verPedidos) { %><a class="stat-link" href="<%= pedidosUrl + "listos" %>"><% } %>
        <div class="stat-card">
            <div class="text-muted small">Pedidos listos</div>
            <div class="stat-value"><%= resumen.getPedidosListo() %></div>
        </div>
        <% if (verPedidos) { %></a><% } %>
    </div>
</div>

<h5 class="mb-3">Pedidos recientes</h5>
<div class="table-responsive">
    <table class="table table-hover align-middle bg-white">
        <thead>
        <tr>
            <th>#</th>
            <th>Cliente</th>
            <th>Tipo de cliente</th><% if (verPedidos) { %><th>Documento / Teléfono</th><% } %>
            <th>Canal</th>
            <th>Total</th>
            <th>Estado</th>
            <th>Fecha</th>
        </tr>
        </thead>
        <tbody>
        <%
            for (Pedido p : resumen.getPedidosRecientes()) {
                String cliente = p.getClienteNombre() != null ? p.getClienteNombre() : "Sin nombre";
        %>
        <tr>
            <td><% if (verPedidos) { %><a href="<%= ctx %>/app/pedidos?action=ver&id=<%= p.getId() %>">#<%= p.getId() %></a><% } else { %>#<%= p.getId() %><% } %></td>
            <td><%= cliente %></td>
            <td><span class="badge <%= "Cliente".equals(p.getTipoComprador()) ? "bg-info text-dark" : ("Invitado".equals(p.getTipoComprador()) ? "bg-warning text-dark" : "bg-secondary") %>"><%= p.getTipoComprador() %></span></td>
            <% if (verPedidos) { %><td><%= p.getDocumentoComprador() != null ? p.getDocumentoComprador() : "-" %><br><span class="small text-muted"><%= p.getTelefonoComprador() != null ? p.getTelefonoComprador() : "-" %></span></td><% } %>
            <td><%= p.getTipoOrigen() %></td>
            <td>S/ <%= p.getTotal() %></td>
            <td><span class="badge bg-secondary badge-estado"><%= p.getEstado() %></span></td>
            <td><%= com.svir.jee.util.Textos.fechaHora(p.getCreatedAt()) %></td>
        </tr>
        <% } %>
        <% if (resumen.getPedidosRecientes().isEmpty()) { %>
        <tr><td colspan="8" class="text-center text-muted">Aún no hay pedidos registrados.</td></tr>
        <% } %>
        </tbody>
    </table>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
