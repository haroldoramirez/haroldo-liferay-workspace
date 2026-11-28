package autenticidade.de.documentos.portlet;

import autenticidade.de.documentos.constants.AutenticidadeDeDocumentosPortletKeys;
import autenticidade.de.documentos.service.TurnstileVerifier;

import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;

import java.io.IOException;

import javax.portlet.Portlet;
import javax.portlet.PortletException;
import javax.portlet.RenderRequest;
import javax.portlet.RenderResponse;

import org.osgi.service.component.annotations.Component;

/**
 * Portlet principal do módulo Autenticidade de Documentos.
 */
@Component(
	property = {
		"com.liferay.portlet.display-category=Angular",
		"com.liferay.portlet.instanceable=true",
		"com.liferay.portlet.requires-namespaced-parameters=false",
		"javax.portlet.init-param.template-path=/",
		"javax.portlet.init-param.view-template=/view.jsp",
		"javax.portlet.name=" + AutenticidadeDeDocumentosPortletKeys.AutenticidadeDeDocumentosPortlet,
		"javax.portlet.resource-bundle=content.Language",
		"javax.portlet.security-role-ref=power-user,user"
	},
	service = Portlet.class
)
public class AutenticidadeDeDocumentosPortlet extends MVCPortlet {

	@Override
	public void doView(RenderRequest renderRequest, RenderResponse renderResponse) throws IOException, PortletException {

		populateTurnstileAttributes(renderRequest);
		super.doView(renderRequest, renderResponse);
		
	}

	protected void populateTurnstileAttributes(RenderRequest renderRequest) {
		renderRequest.setAttribute("turnstileSiteKey", TurnstileVerifier.resolveSiteKey());
	}

}