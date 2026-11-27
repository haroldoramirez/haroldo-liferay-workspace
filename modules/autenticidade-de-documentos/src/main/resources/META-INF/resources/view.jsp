<%@ include file="/init.jsp" %>
<%@ page import="com.liferay.portal.kernel.util.HtmlUtil" %>

<portlet:resourceURL id="/cadastro/salvar" var="salvarCadastroURL" />
<portlet:resourceURL id="/cadastro/estados" var="obterEstadosURL" />

<%
boolean usuarioAutenticado = Boolean.TRUE.equals(renderRequest.getAttribute("usuarioAutenticado"));
String usuarioNome = (String)renderRequest.getAttribute("usuarioNome");
String usuarioEmail = (String)renderRequest.getAttribute("usuarioEmail");
%>

<app-autenticidade-de-documentos
	data-salvar-cadastro-url="<%= salvarCadastroURL %>"
	data-obter-estados-url="<%= obterEstadosURL %>"
	data-portlet-namespace="<portlet:namespace />"
	data-usuario-autenticado="<%= usuarioAutenticado %>"
	data-usuario-nome="<%= usuarioNome != null ? HtmlUtil.escapeAttribute(usuarioNome) : "" %>"
	data-usuario-email="<%= usuarioEmail != null ? HtmlUtil.escapeAttribute(usuarioEmail) : "" %>">
</app-autenticidade-de-documentos>

<script data-senna-track="temporary">
	(function () {
		var mainScriptUrl = '<%= request.getContextPath() %>/dist/main.js';
		if (window.mountAutenticidadeDeDocumentosPortlet) {
			window.mountAutenticidadeDeDocumentosPortlet();
		} else {
			import(mainScriptUrl).then(function () {
				if (window.mountAutenticidadeDeDocumentosPortlet) {
					window.mountAutenticidadeDeDocumentosPortlet();
				}
			}).catch(function (err) {
				console.error('Falha ao importar o bundle Angular:', err);
			});
		}
	})();
</script>