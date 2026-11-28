package autenticidade.de.documentos.constants;

/**
 * Constantes do portlet Autenticidade de Documentos.
 */
public class AutenticidadeDeDocumentosPortletKeys {

	public static final String AutenticidadeDeDocumentosPortlet =
		"autenticidadededocumentos";

	public static final String RESOURCE_VALIDAR_DOCUMENTO =
		"/documento/validar";

	public static final String RESOURCE_CONSULTAR_IDENTIFICADOR =
		"/documento/identificador";

	public static final String TURNSTILE_SITE_KEY_PROPERTY =
		"autenticidade.documentos.turnstile.site.key";
	
	public static final String TURNSTILE_SITE_URL_VERIFY_PROPERTY =
		"autenticidade.documentos.turnstile.site.verify";

	public static final String TURNSTILE_SECRET_KEY_PROPERTY =
		"autenticidade.documentos.turnstile.secret.key";

	public static final String TURNSTILE_TEST_SITE_KEY =
		"1x00000000000000000000AA";
	
	public static final String TURNSTILE_TEST_SITE_URL_VERIFY =
		"https://challenges.cloudflare.com/turnstile/v0/siteverify";

	public static final String TURNSTILE_TEST_SECRET_KEY =
		"1x0000000000000000000000000000000AA";

}