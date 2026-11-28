package mapa.biogas.portlet.action;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.util.ContentTypes;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;
import javax.servlet.http.HttpServletResponse;

import mapa.biogas.constants.MapaBiogasPortletKeys;
import mapa.biogas.dto.PlantaBiogasDTO;
import mapa.biogas.service.PlantaBiogasProvider;

import org.osgi.service.component.annotations.Component;

/**
 * ResourceCommand responsável por expor a lista de plantas de biogás em JSON
 * para o front-end Angular. Preparado para futura integração com API externa.
 */
@Component(
	immediate = true,
	property = {
		"javax.portlet.name=" + MapaBiogasPortletKeys.MapaBiogasPortlet,
		"mvc.command.name=" + MapaBiogasPortletKeys.RESOURCE_LISTAR_PLANTAS
	},
	service = MVCResourceCommand.class
)
public class ListarPlantasBiogasMVCResourceCommand
	extends BaseMVCResourceCommand {

	private static final Log _log = LogFactoryUtil.getLog(
		ListarPlantasBiogasMVCResourceCommand.class);

	private final PlantaBiogasProvider _plantaBiogasProvider =
		new PlantaBiogasProvider();

	@Override
	protected void doServeResource(
			ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		try {
			List<PlantaBiogasDTO> plantas =
				getPlantaBiogasProvider().listarPlantas();

			JSONArray plantasArray = JSONFactoryUtil.createJSONArray();

			for (PlantaBiogasDTO planta : plantas) {
				plantasArray.put(planta.toJSONObject());
			}

			JSONObject responseJSON = JSONFactoryUtil.createJSONObject();

			responseJSON.put("success", true);
			responseJSON.put("total", plantas.size());
			responseJSON.put("plantas", plantasArray);

			writeJsonResponse(
				resourceResponse, HttpServletResponse.SC_OK, responseJSON);
		}
		catch (Exception exception) {
			_log.error(
				"Erro ao carregar a lista de plantas de biogás", exception);

			JSONObject errorJSON = JSONFactoryUtil.createJSONObject();

			errorJSON.put("success", false);
			errorJSON.put(
				"message",
				"Não foi possível carregar as plantas de biogás no servidor.");

			writeJsonResponse(
				resourceResponse,
				HttpServletResponse.SC_INTERNAL_SERVER_ERROR, errorJSON);
		}
	}

	protected PlantaBiogasProvider getPlantaBiogasProvider() {
		return _plantaBiogasProvider;
	}

	private void writeJsonResponse(
			ResourceResponse resourceResponse, int statusCode,
			JSONObject jsonObject)
		throws IOException {

		resourceResponse.setProperty(
			ResourceResponse.HTTP_STATUS_CODE, String.valueOf(statusCode));
		resourceResponse.setContentType(ContentTypes.APPLICATION_JSON);
		resourceResponse.setCharacterEncoding("UTF-8");

		PrintWriter writer = resourceResponse.getWriter();

		writer.write(jsonObject.toString());
		writer.flush();
	}

}
