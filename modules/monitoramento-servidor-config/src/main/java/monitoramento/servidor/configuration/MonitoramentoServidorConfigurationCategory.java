package monitoramento.servidor.configuration;

import com.liferay.configuration.admin.category.ConfigurationCategory;

import org.osgi.service.component.annotations.Component;

/**
 * Registra a categoria dedicada "Monitoramento do Servidor" dentro da seção
 * nativa Plataforma (platform) nas Configurações do Sistema do Liferay 7.4.
 */
@Component(service = ConfigurationCategory.class)
public class MonitoramentoServidorConfigurationCategory implements ConfigurationCategory {

	public static final String CATEGORY_ICON = "cog";
	public static final String CATEGORY_KEY = "monitoramento-servidor";
	public static final String CATEGORY_SECTION = "other";

	@Override
	public String getCategoryIcon() {
		return CATEGORY_ICON;
	}

	@Override
	public String getCategoryKey() {
		return CATEGORY_KEY;
	}

	@Override
	public String getCategorySection() {
		return CATEGORY_SECTION;
	}

}
