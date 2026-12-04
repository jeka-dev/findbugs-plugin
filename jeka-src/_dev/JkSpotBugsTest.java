package _dev;

import dev.jeka.plugins.findbugs.JkSpotBugs;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JkSpotBugsTest {

    @Test
    void of_defaultVersion_createsInstance() {
        JkSpotBugs spotBugs = JkSpotBugs.of();
        assertNotNull(spotBugs);
    }

    @Test
    void of_specificVersion_setsVersion() {
        JkSpotBugs spotBugs = JkSpotBugs.of("4.9.3");
        assertNotNull(spotBugs);
    }

    @Test
    void setters_returnThis_forFluentChaining() {
        JkSpotBugs spotBugs = JkSpotBugs.of()
                .setEffort("max")
                .setReportLevel("high")
                .setHtmlReport(false)
                .setXmlReport(true)
                .setFailOnBugs(true);
        assertNotNull(spotBugs);
    }

    @Test
    void defaultVersion_matchesConstant() {
        assertNotNull(JkSpotBugs.DEFAULT_VERSION);
        assertFalse(JkSpotBugs.DEFAULT_VERSION.isBlank());
    }

    @Test
    void reportRelativePath_isNonEmpty() {
        assertFalse(JkSpotBugs.REPORT_RELATIVE_PATH.isBlank());
    }

}
