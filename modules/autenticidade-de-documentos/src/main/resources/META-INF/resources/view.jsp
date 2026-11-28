<%@ include file="/init.jsp" %>
<%@ page import="com.liferay.portal.kernel.util.HtmlUtil" %>

<!-- O resource URL gera a URL assinada do portlet para usar na requisicao com o paramtro p_auth ou p_p_auth exigido pelo Portal -->
<portlet:resourceURL id="/documento/validar" var="validarDocumentoURL" />
<portlet:resourceURL id="/documento/identificador" var="consultarIdentificadorURL" />

<%
	String turnstileSiteKey = (String) renderRequest.getAttribute("turnstileSiteKey");
%>

<app-autenticidade-de-documentos
	data-validar-documento-url="<%= validarDocumentoURL %>"
	data-consultar-identificador-url="<%= consultarIdentificadorURL %>"
	data-portlet-namespace="<portlet:namespace />"
	data-turnstile-site-key="<%= turnstileSiteKey != null ? HtmlUtil.escapeAttribute(turnstileSiteKey) : "" %>">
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