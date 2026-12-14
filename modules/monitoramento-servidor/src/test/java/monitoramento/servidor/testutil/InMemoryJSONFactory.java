package monitoramento.servidor.testutil;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementação leve em memória de JSONFactory / JSONObject / JSONArray do Liferay
 * para permitir testes unitários puros fora do container OSGi.
 */
public final class InMemoryJSONFactory {

	private InMemoryJSONFactory() {
	}

	public static void register() {
		JSONFactory factory = (JSONFactory) Proxy.newProxyInstance(
			JSONFactory.class.getClassLoader(),
			new Class<?>[] {JSONFactory.class},
			(proxy, method, args) -> {
				String name = method.getName();
				if ("createJSONObject".equals(name)) {
					if (args == null || args.length == 0) {
						return wrapObject(new LinkedHashMap<>());
					}
					Object parsed = new SimpleJsonParser((String) args[0]).parse();
					if (!(parsed instanceof Map<?, ?>)) {
						throw new JSONException("Esperado objeto JSON.");
					}
					@SuppressWarnings("unchecked")
					Map<String, Object> map = (Map<String, Object>) parsed;
					return wrapObject(map);
				}
				if ("createJSONArray".equals(name)) {
					if (args == null || args.length == 0) {
						return wrapArray(new ArrayList<>());
					}
					Object parsed = new SimpleJsonParser((String) args[0]).parse();
					if (!(parsed instanceof List<?>)) {
						throw new JSONException("Esperado array JSON.");
					}
					@SuppressWarnings("unchecked")
					List<Object> list = (List<Object>) parsed;
					return wrapArray(list);
				}
				throw new UnsupportedOperationException(
					"Método não suportado no stub JSONFactory: " + name);
			});

		new JSONFactoryUtil().setJSONFactory(factory);
	}

	private static JSONObject wrapObject(Map<String, Object> backingMap) {
		return (JSONObject) Proxy.newProxyInstance(
			JSONObject.class.getClassLoader(),
			new Class<?>[] {JSONObject.class},
			(proxy, method, args) -> {
				String name = method.getName();
				switch (name) {
					case "put":
						backingMap.put((String) args[0], unwrap(args[1]));
						return proxy;
					case "getString": {
						String key = (String) args[0];
						String defaultValue = args.length > 1 ? (String) args[1] : "";
						Object val = backingMap.get(key);
						return val != null ? String.valueOf(val) : defaultValue;
					}
					case "getInt": {
						String key = (String) args[0];
						int defaultValue = args.length > 1 ? (Integer) args[1] : 0;
						Object val = backingMap.get(key);
						if (val instanceof Number) {
							return ((Number) val).intValue();
						}
						if (val instanceof String) {
							try {
								return Integer.parseInt((String) val);
							}
							catch (NumberFormatException ignored) {
								return defaultValue;
							}
						}
						return defaultValue;
					}
					case "getLong": {
						String key = (String) args[0];
						long defaultValue = args.length > 1 ? (Long) args[1] : 0L;
						Object val = backingMap.get(key);
						if (val instanceof Number) {
							return ((Number) val).longValue();
						}
						if (val instanceof String) {
							try {
								return Long.parseLong((String) val);
							}
							catch (NumberFormatException ignored) {
								return defaultValue;
							}
						}
						return defaultValue;
					}
					case "getDouble": {
						String key = (String) args[0];
						double defaultValue = args.length > 1 ? (Double) args[1] : 0.0;
						Object val = backingMap.get(key);
						if (val instanceof Number) {
							return ((Number) val).doubleValue();
						}
						if (val instanceof String) {
							try {
								return Double.parseDouble((String) val);
							}
							catch (NumberFormatException ignored) {
								return defaultValue;
							}
						}
						return defaultValue;
					}
					case "getBoolean": {
						String key = (String) args[0];
						boolean defaultValue = args.length > 1 ? (Boolean) args[1] : false;
						Object val = backingMap.get(key);
						if (val instanceof Boolean) {
							return val;
						}
						return defaultValue;
					}
					case "getJSONObject": {
						Object val = backingMap.get((String) args[0]);
						if (val instanceof Map<?, ?>) {
							@SuppressWarnings("unchecked")
							Map<String, Object> nested = (Map<String, Object>) val;
							return wrapObject(nested);
						}
						return null;
					}
					case "getJSONArray": {
						Object val = backingMap.get((String) args[0]);
						if (val instanceof List<?>) {
							@SuppressWarnings("unchecked")
							List<Object> nested = (List<Object>) val;
							return wrapArray(nested);
						}
						return null;
					}
					case "has":
						return backingMap.containsKey((String) args[0]);
					case "keys":
						return backingMap.keySet().iterator();
					case "keySet":
						return backingMap.keySet();
					case "length":
						return backingMap.size();
					case "toString":
						return serialize(backingMap);
					case "equals":
						return proxy == args[0];
					case "hashCode":
						return System.identityHashCode(proxy);
					default:
						throw new UnsupportedOperationException(
							"Método não suportado no stub JSONObject: " + name);
				}
			});
	}

	private static JSONArray wrapArray(List<Object> backingList) {
		return (JSONArray) Proxy.newProxyInstance(
			JSONArray.class.getClassLoader(),
			new Class<?>[] {JSONArray.class},
			(proxy, method, args) -> {
				String name = method.getName();
				switch (name) {
					case "put":
						backingList.add(unwrap(args[0]));
						return proxy;
					case "length":
						return backingList.size();
					case "getJSONObject": {
						Object val = backingList.get((Integer) args[0]);
						if (val instanceof Map<?, ?>) {
							@SuppressWarnings("unchecked")
							Map<String, Object> nested = (Map<String, Object>) val;
							return wrapObject(nested);
						}
						return null;
					}
					case "getString": {
						Object val = backingList.get((Integer) args[0]);
						return val != null ? String.valueOf(val) : "";
					}
					case "toString":
						return serialize(backingList);
					case "equals":
						return proxy == args[0];
					case "hashCode":
						return System.identityHashCode(proxy);
					default:
						throw new UnsupportedOperationException(
							"Método não suportado no stub JSONArray: " + name);
				}
			});
	}

	private static Object unwrap(Object value) throws JSONException {
		if (value instanceof JSONObject || value instanceof JSONArray) {
			return new SimpleJsonParser(value.toString()).parse();
		}
		return value;
	}

	private static String serialize(Object value) {
		if (value == null) {
			return "null";
		}
		if (value instanceof String) {
			return quote((String) value);
		}
		if (value instanceof Number || value instanceof Boolean) {
			return String.valueOf(value);
		}
		if (value instanceof Map<?, ?>) {
			StringBuilder sb = new StringBuilder("{");
			Iterator<? extends Map.Entry<?, ?>> it = ((Map<?, ?>) value).entrySet().iterator();
			while (it.hasNext()) {
				Map.Entry<?, ?> entry = it.next();
				sb.append(quote(String.valueOf(entry.getKey())))
					.append(':')
					.append(serialize(entry.getValue()));
				if (it.hasNext()) {
					sb.append(',');
				}
			}
			sb.append('}');
			return sb.toString();
		}
		if (value instanceof List<?>) {
			StringBuilder sb = new StringBuilder("[");
			List<?> list = (List<?>) value;
			for (int i = 0; i < list.size(); i++) {
				sb.append(serialize(list.get(i)));
				if (i + 1 < list.size()) {
					sb.append(',');
				}
			}
			sb.append(']');
			return sb.toString();
		}
		return quote(String.valueOf(value));
	}

	private static String quote(String s) {
		StringBuilder sb = new StringBuilder("\"");
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			switch (c) {
				case '"':
					sb.append("\\\"");
					break;
				case '\\':
					sb.append("\\\\");
					break;
				case '\n':
					sb.append("\\n");
					break;
				case '\r':
					sb.append("\\r");
					break;
				case '\t':
					sb.append("\\t");
					break;
				default:
					sb.append(c);
			}
		}
		sb.append('"');
		return sb.toString();
	}

	private static final class SimpleJsonParser {

		private final String _input;
		private int _pos;

		private SimpleJsonParser(String input) {
			_input = input == null ? "" : input;
		}

		Object parse() throws JSONException {
			skipWhitespace();
			Object value = parseValue();
			skipWhitespace();
			if (_pos != _input.length()) {
				throw new JSONException(
					"Conteúdo inesperado após o fim do JSON na posição " + _pos);
			}
			return value;
		}

		private Object parseValue() throws JSONException {
			skipWhitespace();
			if (_pos >= _input.length()) {
				throw new JSONException("JSON incompleto.");
			}
			char c = _input.charAt(_pos);
			if (c == '{') {
				return parseObject();
			}
			if (c == '[') {
				return parseArray();
			}
			if (c == '"') {
				return parseString();
			}
			if (c == 't' && _input.startsWith("true", _pos)) {
				_pos += 4;
				return Boolean.TRUE;
			}
			if (c == 'f' && _input.startsWith("false", _pos)) {
				_pos += 5;
				return Boolean.FALSE;
			}
			if (c == 'n' && _input.startsWith("null", _pos)) {
				_pos += 4;
				return null;
			}
			if (c == '-' || Character.isDigit(c)) {
				return parseNumber();
			}
			throw new JSONException("Token JSON inválido na posição " + _pos);
		}

		private Map<String, Object> parseObject() throws JSONException {
			Map<String, Object> map = new LinkedHashMap<>();
			_pos++;
			skipWhitespace();
			if (peek('}')) {
				_pos++;
				return map;
			}
			while (true) {
				skipWhitespace();
				if (!peek('"')) {
					throw new JSONException("Esperada chave string no JSON.");
				}
				String key = parseString();
				skipWhitespace();
				expect(':');
				Object val = parseValue();
				map.put(key, val);
				skipWhitespace();
				if (peek(',')) {
					_pos++;
				}
				else if (peek('}')) {
					_pos++;
					return map;
				}
				else {
					int ctxStart = Math.max(0, _pos - 30);
					int ctxEnd = Math.min(_input.length(), _pos + 30);
					throw new JSONException(
						"Esperado ',' ou '}' no objeto JSON na posição " + _pos +
							" perto de: [" + _input.substring(ctxStart, ctxEnd) + "]");
				}
			}
		}

		private List<Object> parseArray() throws JSONException {
			List<Object> list = new ArrayList<>();
			_pos++;
			skipWhitespace();
			if (peek(']')) {
				_pos++;
				return list;
			}
			while (true) {
				list.add(parseValue());
				skipWhitespace();
				if (peek(',')) {
					_pos++;
				}
				else if (peek(']')) {
					_pos++;
					return list;
				}
				else {
					throw new JSONException("Esperado ',' ou ']' no array JSON.");
				}
			}
		}

		private String parseString() throws JSONException {
			expect('"');
			StringBuilder sb = new StringBuilder();
			while (_pos < _input.length()) {
				char c = _input.charAt(_pos++);
				if (c == '"') {
					return sb.toString();
				}
				if (c == '\\') {
					if (_pos >= _input.length()) {
						throw new JSONException("Escape incompleto no JSON.");
					}
					char esc = _input.charAt(_pos++);
					switch (esc) {
						case '"':
							sb.append('"');
							break;
						case '\\':
							sb.append('\\');
							break;
						case '/':
							sb.append('/');
							break;
						case 'n':
							sb.append('\n');
							break;
						case 'r':
							sb.append('\r');
							break;
						case 't':
							sb.append('\t');
							break;
						case 'u':
							String hex = _input.substring(_pos, _pos + 4);
							sb.append((char) Integer.parseInt(hex, 16));
							_pos += 4;
							break;
						default:
							sb.append(esc);
					}
				}
				else {
					sb.append(c);
				}
			}
			throw new JSONException("String JSON não finalizada.");
		}

		private Number parseNumber() throws JSONException {
			int start = _pos;
			if (peek('-')) {
				_pos++;
			}
			while (_pos < _input.length() && Character.isDigit(_input.charAt(_pos))) {
				_pos++;
			}
			boolean isDecimal = false;
			if (peek('.')) {
				isDecimal = true;
				_pos++;
				while (_pos < _input.length() && Character.isDigit(_input.charAt(_pos))) {
					_pos++;
				}
			}
			if (peek('e') || peek('E')) {
				isDecimal = true;
				_pos++;
				if (peek('+') || peek('-')) {
					_pos++;
				}
				while (_pos < _input.length() && Character.isDigit(_input.charAt(_pos))) {
					_pos++;
				}
			}
			String raw = _input.substring(start, _pos);
			try {
				return isDecimal ? Double.parseDouble(raw) : Long.parseLong(raw);
			}
			catch (NumberFormatException nfe) {
				throw new JSONException("Número JSON inválido: " + raw, nfe);
			}
		}

		private void skipWhitespace() {
			while (_pos < _input.length() && Character.isWhitespace(_input.charAt(_pos))) {
				_pos++;
			}
		}

		private boolean peek(char expected) {
			return _pos < _input.length() && _input.charAt(_pos) == expected;
		}

		private void expect(char expected) throws JSONException {
			if (!peek(expected)) {
				throw new JSONException("Esperado '" + expected + "' na posição " + _pos);
			}
			_pos++;
		}

	}

}
