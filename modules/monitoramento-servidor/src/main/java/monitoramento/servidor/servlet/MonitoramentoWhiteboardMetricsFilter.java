package monitoramento.servidor.servlet;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import monitoramento.servidor.service.RequestMetricsTracker;

import org.osgi.service.component.annotations.Component;

/**
 * Filtro complementar registrado via OSGi HTTP Whiteboard em todos os contextos
 * (/o/*, APIs Headless, GraphQL, JAX-RS e WABs) para garantir contabilização
 * de requisições que não percorram a cadeia de filtros do portal. Compartilha o
 * marcador {@link MonitoramentoRequestMetricsFilter#ATTR_REQUEST_COUNTED} para
 * evitar qualquer contagem duplicada.
 */
@Component(
	immediate = true,
	property = {
		"osgi.http.whiteboard.context.select=(|(osgi.http.whiteboard.context.path=*)(osgi.http.whiteboard.context.name=*))",
		"osgi.http.whiteboard.filter.dispatcher=REQUEST",
		"osgi.http.whiteboard.filter.dispatcher=ERROR",
		"osgi.http.whiteboard.filter.name=Monitoramento Servidor Whiteboard Metrics Filter",
		"osgi.http.whiteboard.filter.pattern=/*",
		"service.ranking:Integer=1000"
	},
	service = Filter.class
)
public class MonitoramentoWhiteboardMetricsFilter implements Filter {

	private final RequestMetricsTracker _tracker;

	public MonitoramentoWhiteboardMetricsFilter() {
		this(RequestMetricsTracker.getInstance());
	}

	protected MonitoramentoWhiteboardMetricsFilter(RequestMetricsTracker tracker) {
		_tracker = tracker;
	}

	@Override
	public void init(FilterConfig filterConfig) {
		// Nenhuma inicialização adicional necessária
	}

	@Override
	public void doFilter(
			ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain)
		throws IOException, ServletException {

		if (!(servletRequest instanceof HttpServletRequest) ||
			!(servletResponse instanceof HttpServletResponse)) {

			filterChain.doFilter(servletRequest, servletResponse);
			return;
		}

		try {
			MonitoramentoRequestMetricsFilter.trackHttpRequest(
				_tracker,
				(HttpServletRequest) servletRequest,
				(HttpServletResponse) servletResponse,
				filterChain);
		}
		catch (IOException | ServletException | RuntimeException exception) {
			throw exception;
		}
		catch (Exception exception) {
			throw new ServletException(exception);
		}
	}

	@Override
	public void destroy() {
		// Nenhum recurso externo a liberar
	}

}
