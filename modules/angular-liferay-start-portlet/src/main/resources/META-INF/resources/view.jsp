<%@ include file="/init.jsp" %>

<portlet:resourceURL id="/cadastro/salvar" var="salvarCadastroURL" />

<app-start-portlet
	data-salvar-cadastro-url="<%= salvarCadastroURL %>"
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
