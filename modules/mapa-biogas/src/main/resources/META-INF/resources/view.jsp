<%@ include file="/init.jsp" %>
<%@ page import="com.liferay.portal.kernel.util.HtmlUtil" %>

<portlet:resourceURL id="/mapa/plantas" var="listarPlantasURL" />

<%
	String googleMapsApiKey = (String) renderRequest.getAttribute("googleMapsApiKey");
	String defaultLat = (String) renderRequest.getAttribute("defaultLat");
	String defaultLng = (String) renderRequest.getAttribute("defaultLng");
	String defaultZoom = (String) renderRequest.getAttribute("defaultZoom");
%>

<app-mapa-biogas
	data-portlet-namespace="<portlet:namespace />"
	data-listar-plantas-url="<%= listarPlantasURL %>"
	data-google-maps-api-key="<%= googleMapsApiKey != null ? HtmlUtil.escapeAttribute(googleMapsApiKey) : "" %>"
	data-default-lat="<%= defaultLat != null ? HtmlUtil.escapeAttribute(defaultLat) : "-14.235" %>"
	data-default-lng="<%= defaultLng != null ? HtmlUtil.escapeAttribute(defaultLng) : "-51.9253" %>"
	data-default-zoom="<%= defaultZoom != null ? HtmlUtil.escapeAttribute(defaultZoom) : "4" %>">
</app-mapa-biogas>

<script data-senna-track="temporary">
	(function () {
		var mainScriptUrl = '<%= request.getContextPath() %>/dist/main.js';
		if (window.mountMapaBiogasPortlet) {
			window.mountMapaBiogasPortlet();
		} else {
			import(mainScriptUrl).then(function () {
				if (window.mountMapaBiogasPortlet) {
					window.mountMapaBiogasPortlet();
				}
			}).catch(function (err) {
				console.error('Falha ao importar o bundle Angular do Mapa Biogás:', err);
			});
		}
	})();
</script>
