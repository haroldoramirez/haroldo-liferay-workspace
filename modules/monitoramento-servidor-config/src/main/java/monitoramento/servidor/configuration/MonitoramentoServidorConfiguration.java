package monitoramento.servidor.configuration;

import aQute.bnd.annotation.metatype.Meta;

import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;

/**
 * Configuração OSGi (System Settings) isolada em módulo próprio para habilitar
 * o monitoramento multi-nó via fan-out HTTP paralelo entre os nós Liferay.
 */
@ExtendedObjectClassDefinition(
	category = MonitoramentoServidorConfigurationCategory.CATEGORY_KEY,
	scope = ExtendedObjectClassDefinition.Scope.SYSTEM
)
@Meta.OCD(
	id = "monitoramento.servidor.configuration.MonitoramentoServidorConfiguration",
	localization = "content/Language",
	name = "monitoramento-servidor-configuration-name"
)
public interface MonitoramentoServidorConfiguration {

	@Meta.AD(
		deflt = "false",
		description = "habilitar-cluster-http-description",
		name = "habilitar-cluster-http-name",
		required = false
	)
	public boolean habilitarClusterHttp();

	@Meta.AD(
		deflt = "",
		description = "nos-cluster-urls-description",
		name = "nos-cluster-urls-name",
		required = false
	)
	public String[] nosClusterUrls();

	@Meta.AD(
		deflt = "",
		description = "token-autenticacao-description",
		name = "token-autenticacao-name",
		required = false,
		type = Meta.Type.Password
	)
	public String tokenAutenticacao();

	@Meta.AD(
		deflt = "3000",
		description = "timeout-http-ms-description",
		name = "timeout-http-ms-name",
		required = false
	)
	public int timeoutHttpMs();

}
