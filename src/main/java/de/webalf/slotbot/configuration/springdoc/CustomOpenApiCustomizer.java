package de.webalf.slotbot.configuration.springdoc;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import lombok.NonNull;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.ServerBaseUrlCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Objects;

import static de.webalf.slotbot.constant.Urls.API;

/**
 * Extends the {@link OpenApiConfig}.
 *
 * @author Alf
 * @since 11.06.2023
 */
@Configuration
public class CustomOpenApiCustomizer implements OpenApiCustomizer {
	@Override
	public void customise(@NonNull OpenAPI openApi) {
		//Remove api prefix from all endpoints. It is added to the server url by serverBaseUrlCustomizer
		final Paths newPaths = new Paths();
		openApi.getPaths().keySet().forEach(path -> newPaths.addPathItem(path.replaceFirst("^" + API, ""), openApi.getPaths().get(path)));
		openApi.setPaths(newPaths);

		//Order tags
		TagNames.orderTags(openApi);

		//Remove minLength 0 from all models
		openApi.getComponents().getSchemas().values().forEach(value -> ((Schema<?>) value).getProperties().values().forEach(property -> {
			if (property instanceof final StringSchema schemaProperty &&
					Objects.equals(schemaProperty.getMinLength(), 0)) {
				schemaProperty.setMinLength(null);
			}
		}));
	}

	/**
	 * Adds the api prefix to the server url
	 */
	@Bean
	ServerBaseUrlCustomizer serverBaseUrlCustomizer() {
		return (serverBaseUrl, _) -> serverBaseUrl + API;
	}
}
