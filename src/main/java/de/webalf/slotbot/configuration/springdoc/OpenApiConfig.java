package de.webalf.slotbot.configuration.springdoc;

import de.webalf.slotbot.configuration.authentication.api.TokenAuthFilter;
import de.webalf.slotbot.exception.ExceptionResponse;
import de.webalf.slotbot.model.annotations.springdoc.Resource;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.customizers.PropertyCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDateTime;

import static io.swagger.v3.oas.models.security.SecurityScheme.In.HEADER;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

/**
 * {@link OpenAPI} configuration. Further refined by {@link CustomOpenApiCustomizer}.
 *
 * @author Alf
 * @since 09.10.2021
 */
@Configuration
@RequiredArgsConstructor
public class OpenApiConfig {
	@Value("#{servletContext.contextPath}")
	private String servletContextPath;

	private final TokenAuthFilter tokenAuthFilter;

	//These static strings are needed for the SecurityRequirement annotation. They must be synchronous to the ApiTokenType enum
	public static final String SECURITY_KEY_READ_PUBLIC = "READ_PUBLIC";
	public static final String SECURITY_KEY_READ = "READ";
	public static final String SECURITY_KEY_WRITE = "WRITE";
	public static final String SECURITY_KEY_ADMIN = "ADMIN";

	@Bean
	OpenAPI api() {
		final String authTokenName = tokenAuthFilter.getTokenName();
		return new OpenAPI()
				.info(new Info()
						.title("Slotbot API")
						.description("API für den Slotbot")
						.version("v1")
						.contact(new io.swagger.v3.oas.models.info.Contact()
								.name("Alf")
								.email("slotbot-api@webalf.de"))
						.license(new License()
								.name("GNU Affero General Public License v3.0")
								.url("https://github.com/Alf-Melmac/slotbotServer/blob/master/LICENSE"))
				)
				.components(new Components()
						.addSecuritySchemes(SECURITY_KEY_READ_PUBLIC, apiKeySecurityScheme(authTokenName, SECURITY_KEY_READ_PUBLIC))
						.addSecuritySchemes(SECURITY_KEY_READ, apiKeySecurityScheme(authTokenName, SECURITY_KEY_READ))
						.addSecuritySchemes(SECURITY_KEY_WRITE, apiKeySecurityScheme(authTokenName, SECURITY_KEY_WRITE))
						.addSecuritySchemes(SECURITY_KEY_ADMIN, apiKeySecurityScheme(authTokenName, SECURITY_KEY_ADMIN)))
				;
	}

	private static SecurityScheme apiKeySecurityScheme(String authTokenName, String tokenType) {
		return new SecurityScheme()
				.type(SecurityScheme.Type.APIKEY)
				.in(HEADER)
				.name(authTokenName)
				.description("API Auth Token (" + tokenType + ")");
	}

	/**
	 * {@link LocalDateTime} values are serialized without an offset. The OpenAPI format {@code date-time} (RFC 3339) requires one,
	 * so document them as {@code date-time-local} instead.
	 *
	 * @see <a href="https://spec.openapis.org/registry/format/date-time-local">date-time-local</a>
	 */
	@Bean
	PropertyCustomizer localDateTimeFormatCustomizer() {
		return (property, type) -> {
			if (Json.mapper().constructType(type.getType()).getRawClass() == LocalDateTime.class) {
				property.setFormat("date-time-local");
			}
			return property;
		};
	}

	@Bean
	OperationCustomizer customizeOperation() {
		return (operation, handlerMethod) -> {
			if (handlerMethod.hasMethodAnnotation(SecurityRequirement.class) || handlerMethod.getMethod().getDeclaringClass().getAnnotation(SecurityRequirement.class) != null) {
				operation.responses(operation.getResponses()
						.addApiResponse("403", new ApiResponse().description("Forbidden")));
			}
			if (handlerMethod.hasMethodAnnotation(Resource.class)) {
				final Schema<ExceptionResponse> exceptionResponseSchema = new Schema<>();
				exceptionResponseSchema.set$ref(ExceptionResponse.class.getSimpleName());
				//noinspection DataFlowIssue hasMethodAnnotation ensured the presence of the Resource annotation
				operation.responses(operation.getResponses()
						.addApiResponse("404", new ApiResponse()
								.description("Not Found")
								.content(new Content()
										.addMediaType(APPLICATION_JSON_VALUE, new MediaType()
												.schema(exceptionResponseSchema)
												.example("""
																{
																    "errorMessage": "Resource not found",
																    "requestedURI": "%s"
																}""".formatted(
												servletContextPath +
														handlerMethod.getMethod().getDeclaringClass().getAnnotation(RequestMapping.class).value()[0] +
														handlerMethod.getMethodAnnotation(Resource.class).value())
														.replaceAll("(?<!^)\\{[^}]*}", "123"))
										))));
			}
			return operation;
		};
	}
}
