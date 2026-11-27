<%@ include file="/init.jsp" %>
<%@ page import="com.liferay.portal.kernel.util.HtmlUtil" %>

<portlet:resourceURL id="/cadastro/salvar" var="salvarCadastroURL" />
<portlet:resourceURL id="/cadastro/estados" var="obterEstadosURL" />

<%
boolean usuarioAutenticado = Boolean.TRUE.equals(renderRequest.getAttribute("usuarioAutenticado"));
String usuarioNome = (String)renderRequest.getAttribute("usuarioNome");
String usuarioEmail = (String)renderRequest.getAttribute("usuarioEmail");
%>

<app-start-portlet
	data-salvar-cadastro-url="<%= salvarCadastroURL %>"
	data-obter-estados-url="<%= obterEstadosURL %>"
	data-portlet-namespace="<portlet:namespace />"
	data-usuario-autenticado="<%= usuarioAutenticado %>"
	data-usuario-nome="<%= usuarioNome != null ? HtmlUtil.escapeAttribute(usuarioNome) : "" %>"
	data-usuario-email="<%= usuarioEmail != null ? HtmlUtil.escapeAttribute(usuarioEmail) : "" %>">
</app-start-portlet>

<script data-senna-track="temporary">
	(function () {
		var mainScriptUrl = '<%= request.getContextPath() %>/dist/main.js';
		if (window.mountStartPortlet) {
			window.mountStartPortlet();
		} else {
			import(mainScriptUrl).then(function () {
				if (window.mountStartPortlet) {
					window.mountStartPortlet();
				}
			}).catch(function (err) {
				console.error('Falha ao importar o bundle Angular:', err);
			});
		}
	})();
</script>
