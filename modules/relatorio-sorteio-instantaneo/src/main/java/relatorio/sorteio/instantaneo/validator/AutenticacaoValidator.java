package relatorio.sorteio.instantaneo.validator;

import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;

import javax.portlet.PortletRequest;

/**
 * Verifica se a requisição do portlet pertence a um usuário autenticado
 * (não visitante) no Liferay Portal.
 */
public final class AutenticacaoValidator {

	private AutenticacaoValidator() {
	}

	public static boolean isUsuarioAutenticado(PortletRequest portletRequest) {
		
		if (portletRequest == null) {
			return false;
		}

		ThemeDisplay themeDisplay = (ThemeDisplay)portletRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		if ((themeDisplay == null) || !themeDisplay.isSignedIn()) {
			return false;
		}

		User user = themeDisplay.getUser();

		return (user != null) && !user.isGuestUser();
		
	}

}