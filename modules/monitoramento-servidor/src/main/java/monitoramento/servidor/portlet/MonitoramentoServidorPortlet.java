package monitoramento.servidor.portlet;

import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;

import java.io.IOException;

import javax.portlet.Portlet;
import javax.portlet.PortletException;
import javax.portlet.RenderRequest;
import javax.portlet.RenderResponse;

import monitoramento.servidor.constants.MonitoramentoServidorPortletKeys;
import monitoramento.servidor.security.MonitoramentoSecurityValidator;

import org.osgi.service.component.annotations.Component;

/**
 * Portlet Angular 21 para monitoramento em tempo real das métricas e do status
 * do servidor onde o Liferay está em execução. Emite token efêmero por sessão
 * apenas para usuários autenticados.
 */
@Component(
	property = {
		"com.liferay.portlet.display-category=Angular",
		"com.liferay.portlet.instanceable=true",
		"javax.portlet.init-param.template-path=/",
		"javax.portlet.init-param.view-template=/view.jsp",
		"javax.portlet.name=" + MonitoramentoServidorPortletKeys.MONITORAMENTO_SERVIDOR,
		"javax.portlet.resource-bundle=content.Language",
		"javax.portlet.security-role-ref=power-user,user"
	},
	service = Portlet.class
)
public class MonitoramentoServidorPortlet extends MVCPortlet {

	private final MonitoramentoSecurityValidator _securityValidator;

	public MonitoramentoServidorPortlet() {
		this(new MonitoramentoSecurityValidator());
	}

	protected MonitoramentoServidorPortlet(MonitoramentoSecurityValidator securityValidator) {
		_securityValidator = securityValidator;
	}

	@Override
	public void doView(RenderRequest renderRequest, RenderResponse renderResponse)
		throws IOException, PortletException {

		populateAuthenticatedUserAttributes(renderRequest);

		super.doView(renderRequest, renderResponse);
	}

	protected void populateAuthenticatedUserAttributes(RenderRequest renderRequest) {
		ThemeDisplay themeDisplay = (ThemeDisplay) renderRequest.getAttribute(WebKeys.THEME_DISPLAY);

		boolean autenticado = false;
		String nome = "";
		String email = "";
		String pageToken = "";

		if ((themeDisplay != null) && themeDisplay.isSignedIn()) {
			User user = themeDisplay.getUser();

			if ((user != null) && !user.isGuestUser() && user.isActive()) {
				autenticado = true;
				nome = user.getFullName() != null ? user.getFullName().trim() : "";
				email = user.getEmailAddress() != null ? user.getEmailAddress().trim() : "";
				pageToken = _securityValidator.issuePageToken(renderRequest, user.getUserId());
			}
		}

		renderRequest.setAttribute("usuarioAutenticado", autenticado);
		renderRequest.setAttribute("usuarioNome", nome);
		renderRequest.setAttribute("usuarioEmail", email);
		renderRequest.setAttribute("pageToken", pageToken);
	}

}
