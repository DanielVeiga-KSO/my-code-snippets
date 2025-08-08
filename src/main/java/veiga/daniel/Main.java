package veiga.daniel;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.experimental.SuperBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Main {

    private static final Logger logger = LoggerFactory.getLogger("default");
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static void main(String[] args) throws JsonProcessingException {

        var dataDogEndpointsJsonString =
                readFromFile("src/main/resources/input/datadog-endpoints-calledatleastonce-06month.json");
        var springActuatorMappingsJsonString =
                readFromFile("src/main/resources/input/spring-actuator-mappings.json");

        JsonNode dataDogEndpointsJsonNode = objectMapper.readTree(dataDogEndpointsJsonString);
        JsonNode springActuatorMappingsJsonNode = objectMapper.readTree(springActuatorMappingsJsonString);

        List<Endpoint> dataDogEndpoints = new ArrayList<>();
        dataDogEndpointsJsonNode.path("data").forEach(node ->
                dataDogEndpoints.add(Endpoint.builder()
                        .path(node.path("attributes").path("path").textValue())
                        .httpMethod(node.path("attributes").path("method").textValue())
                        .build())
        );


        List<SpringActuatorMapping> springActuatorMappings = new ArrayList<>();
        springActuatorMappingsJsonNode
                .at("/contexts/DCO Creatives/mappings/dispatcherServlets/dispatcherServlet")
                .forEach(node -> {

                    var handlerMethodNode = node.at("/details/handlerMethod");
                    var requestMappingConditionsNode = node.at("/details/requestMappingConditions");

                    var springActuatorMapping = SpringActuatorMapping.builder()
                            .javaClassName(handlerMethodNode.path("className").textValue())
                            .javaMethodName(handlerMethodNode.path("name").textValue())
                            .build();

                    requestMappingConditionsNode.path("patterns").forEach(pattern ->
                            springActuatorMapping.setPath(pattern.textValue())
                    );

                    if (springActuatorMapping.getPath() == null || EXCLUSIONS.contains(springActuatorMapping.getPath()))
                        return;

                    requestMappingConditionsNode.path("methods").forEach(method ->
                            springActuatorMapping.setHttpMethod(method.textValue())
                    );

                    springActuatorMappings.add(springActuatorMapping);

                });


        springActuatorMappings.stream()
                .filter(springActuatorMapping -> !dataDogEndpoints.contains(springActuatorMapping))
                .sorted()
                .forEach(springActuatorMapping -> logger.info(springActuatorMapping.toString()));


    }

    @Data
    @SuperBuilder
    private static final class SpringActuatorMapping extends Endpoint implements Comparable<SpringActuatorMapping> {

        private String javaClassName;
        private String javaMethodName;

        @Override
        public String toString() {
            return String.format("%s - %s - %s#%s", super.getPath(), super.getHttpMethod(), javaClassName,
                    javaMethodName);
        }

        @Override
        public int compareTo(SpringActuatorMapping o) {
            return super.getPath().compareTo(o.getPath());
        }

        @Override
        public boolean equals(Object o) {
            return super.equals(o);
        }

        @Override
        public int hashCode() {
            return Objects.hash(super.hashCode(), javaClassName, javaMethodName);
        }
    }

    @Data
    @SuperBuilder
    private static class Endpoint {

        private String path;
        private String httpMethod;

    }


    private static String readFromFile(String path) {

        Path filePath = Paths.get(path);

        try {
            return Files.readString(filePath, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static final List<String> EXCLUSIONS = List.of(
            "/quartz",
            "/beans",
            "/heapdump",
            "/quartz/{jobsOrTriggers}",
            "/loggers/{name}",
            "/metrics",
            "/scheduledtasks",
            "/health/**",
            "/caches",
            "/env/{toMatch}",
            "/loggers",
            "/configprops",
            "/caches/{cache}",
            "/logfile",
            "/metrics/{requiredMetricName}",
            "/threaddump",
            "/mappings",
            "/conditions",
            "/quartz/{jobsOrTriggers}/{group}/{name}",
            "/integrationgraph",
            "/flyway",
            "/configprops/{prefix}",
            "/env",
            "/quartz/{jobsOrTriggers}/{group}",
            "/swagger-resources",
            "/swagger-resources/configuration/security",
            "/swagger-resources/configuration/ui",
            "/error");

}