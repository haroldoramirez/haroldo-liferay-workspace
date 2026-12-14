<%@ include file="/init.jsp" %>
<%@ page import="com.liferay.portal.kernel.util.HtmlUtil" %>

<portlet:resourceURL id="/metricas/status" var="obterMetricasURL" />
<portlet:resourceURL id="/metricas/gc" var="executarGcURL" />

<%
boolean usuarioAutenticado = Boolean.TRUE.equals(renderRequest.getAttribute("usuarioAutenticado"));
String usuarioNome = (String)renderRequest.getAttribute("usuarioNome");
String usuarioEmail = (String)renderRequest.getAttribute("usuarioEmail");
%>

<app-monitoramento-servidor
	data-obter-metricas-url="<%= obterMetricasURL %>"
	data-executar-gc-url="<%= executarGcURL %>"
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
