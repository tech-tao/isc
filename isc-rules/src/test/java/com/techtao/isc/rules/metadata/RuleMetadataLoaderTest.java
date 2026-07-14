package com.techtao.isc.rules.metadata;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class RuleMetadataLoaderTest {

    @Test
    void load_allRulesPresent() throws Exception {
        RuleMetadataLoader loader = new RuleMetadataLoader();
        loader.load();

        assertThat(loader.getMetadata("NBC-9.23.3.1-EXIT-WIDTH")).isNotNull();
        assertThat(loader.getMetadata("NBC-9.23.3.1-EXIT-WIDTH").nbcReference())
            .isEqualTo("NBC 2020 9.23.3.1.");
        assertThat(loader.getMetadata("NBC-9.10.19.5-CO-ALARM")).isNotNull();
        assertThat(loader.getMetadata("DOES-NOT-EXIST")).isNull();
    }

    @Test
    void load_allTwentyThreeRulesLoaded() throws Exception {
        RuleMetadataLoader loader = new RuleMetadataLoader();
        loader.load();

        String[] expectedIds = {
            "NBC-9.5.1.1-LIVE-LOAD", "NBC-9.5.2.1-SNOW-LOAD",
            "NBC-9.8.1.1-FOUNDATION-DEPTH", "NBC-9.8.4.1-STAIR-WIDTH",
            "NBC-9.9.1.1-ROOF-SLOPE", "NBC-9.9.3.1-OVERHANG", "NBC-9.9.2.1-DRAINAGE",
            "NBC-9.10.9.1-FIRE-SEPARATION", "NBC-9.10.19.1-SMOKE-DETECTOR",
            "NBC-9.10.14.1-EGRESS-WINDOW", "NBC-9.10.3.1-FIRE-RESISTANCE",
            "NBC-9.10.19.5-CO-ALARM",
            "NBC-9.23.3.1-EXIT-WIDTH", "NBC-9.23.4.1-CORRIDOR-HEIGHT",
            "NBC-9.23.8.1-STAIR-RISER", "NBC-9.23.8.2-STAIR-TREAD",
            "NBC-9.23.9.1-STAIR-HEADROOM", "NBC-9.23.2.1-EXIT-COUNT",
            "NBC-9.23.10.1-HANDRAIL", "NBC-9.23.11.1-GUARD-HEIGHT",
            "NBC-9.32.1.1-HEATING-TEMP", "NBC-9.32.3.1-BATH-VENT",
            "NBC-9.32.2.1-VENTILATION"
        };
        for (String id : expectedIds) {
            assertThat(loader.getMetadata(id)).as("Missing metadata for " + id).isNotNull();
        }
    }
}
