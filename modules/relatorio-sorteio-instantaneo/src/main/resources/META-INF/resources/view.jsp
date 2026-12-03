<%@ include file="/init.jsp" %>

<portlet:resourceURL id="/relatorio/consultar" var="consultarRelatorioURL" />
<portlet:resourceURL id="/relatorio/exportar-ganhadores" var="exportarGanhadoresURL" />

<app-relatorio-sorteio-instantaneo
	data-consultar-relatorio-url="<%= consultarRelatorioURL %>"
	data-exportar-ganhadores-url="<%= exportarGanhadoresURL %>"
	data-portlet-namespace="<portlet:namespace />">
</app-relatorio-sorteio-instantaneo>

<script data-senna-track="temporary">
	(function () {
		var mainScriptUrl = '<%= request.getContextPath() %>/dist/main.js';
		if (window.mountRelatorioSorteioInstantaneoPortlet) {
			window.mountRelatorioSorteioInstantaneoPortlet();
		} else {
			import(mainScriptUrl).then(function () {
				if (window.mountRelatorioSorteioInstantaneoPortlet) {
					window.mountRelatorioSorteioInstantaneoPortlet();
				}
			}).catch(function (err) {
				console.error('Falha ao importar o bundle Angular:', err);
			});
		}
	})();
</script>