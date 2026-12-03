package relatorio.sorteio.instantaneo.validator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;

import javax.portlet.ResourceRequest;

import org.junit.jupiter.api.Test;

class AutenticacaoValidatorTest {

	@Test
	void deveRetornarTrueParaUsuarioAutenticadoNaoVisitante() {
		ResourceRequest request = mock(ResourceRequest.class);
		ThemeDisplay themeDisplay = mock(ThemeDisplay.class);
		User user = mock(User.class);

		when(request.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(
			themeDisplay);
		when(themeDisplay.isSignedIn()).thenReturn(true);
		when(themeDisplay.getUser()).thenReturn(user);
		when(user.isGuestUser()).thenReturn(false);

		assertTrue(AutenticacaoValidator.isUsuarioAutenticado(request));
	}

	@Test
	void deveRetornarFalseParaUsuarioVisitante() {
		ResourceRequest request = mock(ResourceRequest.class);
		ThemeDisplay themeDisplay = mock(ThemeDisplay.class);
		User user = mock(User.class);

		when(request.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(
			themeDisplay);
		when(themeDisplay.isSignedIn()).thenReturn(true);
		when(themeDisplay.getUser()).thenReturn(user);
		when(user.isGuestUser()).thenReturn(true);

		assertFalse(AutenticacaoValidator.isUsuarioAutenticado(request));
	}

	@Test
	void deveRetornarFalseQuandoNaoEstiverLogadoOuThemeDisplayForNulo() {
		assertFalse(AutenticacaoValidator.isUsuarioAutenticado(null));

		ResourceRequest requestSemTheme = mock(ResourceRequest.class);
		when(requestSemTheme.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(
			null);
		assertFalse(AutenticacaoValidator.isUsuarioAutenticado(requestSemTheme));

		ResourceRequest requestDeslogado = mock(ResourceRequest.class);
		ThemeDisplay themeDisplay = mock(ThemeDisplay.class);
		when(requestDeslogado.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(
			themeDisplay);
		when(themeDisplay.isSignedIn()).thenReturn(false);
		assertFalse(
			AutenticacaoValidator.isUsuarioAutenticado(requestDeslogado));

		when(themeDisplay.isSignedIn()).thenReturn(true);
		when(themeDisplay.getUser()).thenReturn(null);
		assertFalse(
			AutenticacaoValidator.isUsuarioAutenticado(requestDeslogado));
	}

}
