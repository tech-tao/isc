package com.techtao.isc.rules.metadata;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class RuleMetadataLoader {
    private static final Logger log = LoggerFactory.getLogger(RuleMetadataLoader.class);
    private Map<String, RuleMetadata> metadata;

    @PostConstruct
    public void load() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        metadata = mapper.readValue(
            new ClassPathResource("rules-metadata.json").getInputStream(),
            new TypeReference<Map<String, RuleMetadata>>() {}
        );
        log.info("Loaded {} rule metadata entries", metadata.size());
    }

    public RuleMetadata getMetadata(String ruleId) {
        return metadata.get(ruleId);
    }
}
