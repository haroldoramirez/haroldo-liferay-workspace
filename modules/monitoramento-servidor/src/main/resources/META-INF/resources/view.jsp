<%@ include file="/init.jsp" %>
<%@ page import="com.liferay.portal.kernel.util.HtmlUtil" %>

<%
boolean usuarioAutenticado = Boolean.TRUE.equals(renderRequest.getAttribute("usuarioAutenticado"));
String usuarioNome = (String)renderRequest.getAttribute("usuarioNome");
String usuarioEmail = (String)renderRequest.getAttribute("usuarioEmail");
String pageToken = (String)renderRequest.getAttribute("pageToken");
%>

<c:if test="<%= usuarioAutenticado %>">
	<portlet:resourceURL id="/metricas/status" var="obterMetricasURL" />
	<portlet:resourceURL id="/metricas/gc" var="executarGcURL" />
</c:if>

<app-monitoramento-servidor
	data-obter-metricas-url="<%= usuarioAutenticado ? pageContext.getAttribute("obterMetricasURL") : "" %>"
	data-executar-gc-url="<%= usuarioAutenticado ? pageContext.getAttribute("executarGcURL") : "" %>"
	data-page-token="<%= usuarioAutenticado && pageToken != null ? HtmlUtil.escapeAttribute(pageToken) : "" %>"
	data-portlet-namespace="<portlet:namespace />"
	data-usuario-autenticado="<%= usuarioAutenticado %>"
	data-usuario-nome="<%= usuarioNome != null ? HtmlUtil.escapeAttribute(usuarioNome) : "" %>"
	data-usuario-email="<%= usuarioEmail != null ? HtmlUtil.escapeAttribute(usuarioEmail) : "" %>">
</app-monitoramento-servidor>

<script data-senna-track="temporary">
	(function () {
		var mainScriptUrl = '<%= request.getContextPath() %>/dist/main.js';
		if (window.mountMonitoramentoServidorPortlet) {
			window.mountMonitoramentoServidorPortlet();
		} else {
			import(mainScriptUrl).then(function () {
				if (window.mountMonitoramentoServidorPortlet) {
					window.mountMonitoramentoServidorPortlet();
				}
			}).catch(function (err) {
				console.error('Falha ao importar o bundle Angular de Monitoramento do Servidor:', err);
			});
		}
	})();
</script>
