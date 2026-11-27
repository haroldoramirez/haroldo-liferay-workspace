package autenticidade.de.documentos.portlet;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;

import javax.portlet.RenderRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AutenticidadeDeDocumentosPortletTest {

	private AutenticidadeDeDocumentosPortlet portlet;
	private RenderRequest renderRequest;

	@BeforeEach
	void setUp() {
		portlet = new AutenticidadeDeDocumentosPortlet();
		renderRequest = mock(RenderRequest.class);
	}

	@Test
	void devePreencherNomeEEmailQuandoUsuarioEstiverAutenticado() {
		ThemeDisplay themeDisplay = mock(ThemeDisplay.class);
		User user = mock(User.class);

		when(renderRequest.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(
			themeDisplay);
		when(themeDisplay.isSignedIn()).thenReturn(true);
		when(themeDisplay.getUser()).thenReturn(user);
		when(user.isGuestUser()).thenReturn(false);
		when(user.getFullName()).thenReturn("  Haroldo Silva  ");
		when(user.getEmailAddress()).thenReturn(" haroldo@exemplo.com ");

		portlet.populateAuthenticatedUserAttributes(renderRequest);

		verify(renderRequest).setAttribute("usuarioAutenticado", true);
		verify(renderRequest).setAttribute("usuarioNome", "Haroldo Silva");
		verify(renderRequest).setAttribute(
			"usuarioEmail", "haroldo@exemplo.com");
	}

	@Test
	void deveDefinirNaoAutenticadoQuandoUsuarioForVisitante() {
		ThemeDisplay themeDisplay = mock(ThemeDisplay.class);

		when(renderRequest.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(
			themeDisplay);
		when(themeDisplay.isSignedIn()).thenReturn(false);

		portlet.populateAuthenticatedUserAttributes(renderRequest);

		verify(renderRequest).setAttribute("usuarioAutenticado", false);
		verify(renderRequest).setAttribute("usuarioNome", "");
		verify(renderRequest).setAttribute("usuarioEmail", "");
	}

	@Test
	void deveDefinirNaoAutenticadoQuandoThemeDisplayForNulo() {
		when(renderRequest.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(null);

		portlet.populateAuthenticatedUserAttributes(renderRequest);

		verify(renderRequest).setAttribute("usuarioAutenticado", false);
		verify(renderRequest).setAttribute("usuarioNome", "");
		verify(renderRequest).setAttribute("usuarioEmail", "");
	}

}