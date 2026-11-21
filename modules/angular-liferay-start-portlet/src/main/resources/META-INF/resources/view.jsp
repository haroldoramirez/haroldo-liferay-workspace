<%@ include file="/init.jsp" %>

<portlet:resourceURL id="/cadastro/salvar" var="salvarCadastroURL" />
<portlet:resourceURL id="/cadastro/estados" var="obterEstadosURL" />

<app-start-portlet
	data-salvar-cadastro-url="<%= salvarCadastroURL %>"
	data-obter-estados-url="<%= obterEstadosURL %>"
	data-portlet-namespace="<portlet:namespace />">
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
