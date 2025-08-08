package veiga.daniel;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class Main {

    private static final Logger logger = LoggerFactory.getLogger("default");
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static void main(String[] args) throws JsonProcessingException {

        var dataDogEndpointsJsonString =
                readFromFile("src/main/resources/input/datadog-endpoints-calledatleastonce-06month.json");

        var springActuatorMappingsJsonString =
                readFromFile("src/main/resources/input/spring-actuator-mappings.json");

        JsonNode dataDogEndpointsJsonNode = objectMapper.readTree(dataDogEndpointsJsonString);
        Set<String> dataDogEndpoints = new HashSet<>();
        dataDogEndpointsJsonNode.path("data").forEach(node ->
                dataDogEndpoints.add(node.path("attributes").path("path").textValue())
        );

        JsonNode springActuatorMappingsJsonNode = objectMapper.readTree(springActuatorMappingsJsonString);
        Set<String> springMappingsPaths = new LinkedHashSet<>();

        springActuatorMappingsJsonNode
                .path("contexts")
                .path("DCO Creatives")
                .path("mappings")
                .path("dispatcherServlets")
                .path("dispatcherServlet").forEach(node ->
                        node
                                .path("details")
                                .path("requestMappingConditions")
                                .path("patterns").forEach(pattern ->
                                        springMappingsPaths.add(pattern.textValue())
                                )
                );


        springMappingsPaths.stream()
                .filter(springMappingPath -> !dataDogEndpoints.contains(springMappingPath))
                .filter(springMappingPath -> !EXCLUSIONS.contains(springMappingPath))
                .sorted()
                .forEach(logger::info);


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
            "/quartz/{jobsOrTriggers}/{group}");

}