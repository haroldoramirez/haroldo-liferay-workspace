package mapa.biogas.portlet;

import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;

import java.io.IOException;

import javax.portlet.Portlet;
import javax.portlet.PortletException;
import javax.portlet.RenderRequest;
import javax.portlet.RenderResponse;

import mapa.biogas.constants.MapaBiogasPortletKeys;
import mapa.biogas.service.GoogleMapsConfigResolver;

import org.osgi.service.component.annotations.Component;

/**
 * Portlet principal do módulo Mapa Biogás.
 */
@Component(
	property = {
		"com.liferay.portlet.display-category=Angular",
		"com.liferay.portlet.instanceable=true",
		"com.liferay.portlet.requires-namespaced-parameters=false",
		"javax.portlet.init-param.template-path=/",
		"javax.portlet.init-param.view-template=/view.jsp",
		"javax.portlet.name=" + MapaBiogasPortletKeys.MapaBiogasPortlet,
		"javax.portlet.resource-bundle=content.Language",
		"javax.portlet.security-role-ref=power-user,user"
	},
	service = Portlet.class
)
public class MapaBiogasPortlet extends MVCPortlet {

	@Override
	public void doView(
			RenderRequest renderRequest, RenderResponse renderResponse)
		throws IOException, PortletException {

		populateMapAttributes(renderRequest);

		super.doView(renderRequest, renderResponse);
	}

	protected void populateMapAttributes(RenderRequest renderRequest) {
		renderRequest.setAttribute(
			"googleMapsApiKey", GoogleMapsConfigResolver.resolveApiKey());
		renderRequest.setAttribute(
			"defaultLat",
			String.valueOf(MapaBiogasPortletKeys.BRASIL_DEFAULT_LAT));
		renderRequest.setAttribute(
			"defaultLng",
			String.valueOf(MapaBiogasPortletKeys.BRASIL_DEFAULT_LNG));
		renderRequest.setAttribute(
			"defaultZoom",
			String.valueOf(MapaBiogasPortletKeys.BRASIL_DEFAULT_ZOOM));
	}

}
