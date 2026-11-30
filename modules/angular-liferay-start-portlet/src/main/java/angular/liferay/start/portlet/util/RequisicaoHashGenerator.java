package angular.liferay.start.portlet.util;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Gera um hash SHA-256 aleatório e único para identificar cada requisição
 * recebida pelos ResourceCommands do portlet.
 */
public final class RequisicaoHashGenerator {

	private static final int _RANDOM_BYTES_LENGTH = 32;

	private static final SecureRandom _SECURE_RANDOM = new SecureRandom();

	private RequisicaoHashGenerator() {
	}

	public static String gerarHash() {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");

			byte[] randomBytes = new byte[_RANDOM_BYTES_LENGTH];
			_SECURE_RANDOM.nextBytes(randomBytes);

			digest.update(randomBytes);
			digest.update(
				UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8));
			digest.update(
				ByteBuffer.allocate(Long.BYTES)
					.putLong(System.nanoTime())
					.array());

			return HexFormat.of().formatHex(digest.digest());
		}
		catch (NoSuchAlgorithmException nsae) {
			throw new IllegalStateException(
				"Algoritmo SHA-256 indisponível na JVM.", nsae);
		}
	}

}
