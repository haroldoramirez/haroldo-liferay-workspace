package angular.liferay.start.portlet.portlet.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import angular.liferay.start.portlet.testutil.InMemoryJSONFactory;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.util.ContentTypes;

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SalvarCadastroMVCResourceCommandTest {

	private SalvarCadastroMVCResourceCommand command;
	private ResourceRequest resourceRequest;
	private ResourceResponse resourceResponse;
	private StringWriter responseBody;

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@BeforeEach
	void setUp() throws Exception {
		command = new SalvarCadastroMVCResourceCommand() {
			@Override
			protected long getDelayMs() {
				return 0L;
			}
		};

		resourceRequest = mock(ResourceRequest.class);
		resourceResponse = mock(ResourceResponse.class);
		responseBody = new StringWriter();

		when(resourceResponse.getWriter()).thenReturn(new PrintWriter(responseBody));
	}

	@Test
	void deveProcessarCadastroValidoComStatus200() throws Exception {
		String jsonPayload =
			"{\"nomeRazaoSocial\":\"Ana Pereira\"," +
			"\"telefone\":\"(11) 98765-4321\"," +
			"\"cpfCnpj\":\"529.982.247-25\"," +
			"\"dataNascimento\":\"1995-06-12\"," +
			"\"estado\":\"SP\"}";

		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(jsonPayload.getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "200");
		verify(resourceResponse).setContentType(ContentTypes.APPLICATION_JSON);

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertTrue(result.getBoolean("success"));
		String hash = result.getString("hash");
		assertNotNull(hash);
		assertTrue(hash.matches("^[0-9a-f]{64}$"));
		JSONObject dados = result.getJSONObject("dados");
		assertNotNull(dados);
		assertEquals("Ana Pereira", dados.getString("nomeRazaoSocial"));
		assertEquals("11987654321", dados.getString("telefone"));
		assertEquals("52998224725", dados.getString("cpfCnpj"));
		assertEquals("1995-06-12", dados.getString("dataNascimento"));
		assertEquals("SP", dados.getString("estado"));
		assertEquals(hash, dados.getString("hash"));
	}

	@Test
	void deveRetornar400QuandoCamposForemInvalidos() throws Exception {
		String jsonPayload =
			"{\"nomeRazaoSocial\":\"Ab\"," +
			"\"telefone\":\"123\"," +
			"\"cpfCnpj\":\"11111111111\"," +
			"\"dataNascimento\":\"2099-01-01\"," +
			"\"estado\":\"ZZ\"}";

		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(jsonPayload.getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "400");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		assertTrue(result.getString("hash").matches("^[0-9a-f]{64}$"));
		JSONObject errors = result.getJSONObject("errors");
		assertNotNull(errors);
		assertTrue(errors.has("nomeRazaoSocial"));
		assertTrue(errors.has("telefone"));
		assertTrue(errors.has("cpfCnpj"));
		assertTrue(errors.has("dataNascimento"));
		assertTrue(errors.has("estado"));
	}

	@Test
	void deveRetornar500QuandoJsonForMalformado() throws Exception {
		String jsonInvalido = "{nao-e-json";

		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(jsonInvalido.getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "500");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
	}

}
