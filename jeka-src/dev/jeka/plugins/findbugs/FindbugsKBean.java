package dev.jeka.plugins.findbugs;

import dev.jeka.core.api.depmanagement.JkDepSuggest;
import dev.jeka.core.api.project.JkProject;
import dev.jeka.core.api.utils.JkUtilsString;
import dev.jeka.core.tool.JkDoc;
import dev.jeka.core.tool.JkDocUrl;
import dev.jeka.core.tool.JkPostInit;
import dev.jeka.core.tool.JkSuggest;
import dev.jeka.core.tool.KBean;
import dev.jeka.core.tool.builtins.project.ProjectKBean;

import java.nio.file.Paths;

/**
 * Runs SpotBugs static analysis on compiled Java bytecode.
 * <p>
 * SpotBugs is the actively maintained successor to FindBugs. It scans compiled
 * {@code .class} files for common bugs such as null-pointer dereferences, resource
 * leaks and incorrect API usage.
 * <p>
 * When {@link #configureProject} is {@code true} (the default), this KBean registers
 * SpotBugs as a post-compile action on {@link ProjectKBean}, so analysis runs
 * automatically as part of {@code jeka project: pack}.
 * <p>
 * Reports are written to {@code jeka-output/spotbugs-report/} (HTML and/or XML).
 */
@JkDoc("Run SpotBugs static analysis on compiled bytecode.")
@JkDocUrl("https://github.com/jeka-dev/findbugs-plugin")
public class FindbugsKBean extends KBean {

    @JkDoc("SpotBugs analysis effort level: min, default, or max. Higher effort is more thorough but slower.")
    @JkSuggest({"min", "default", "max"})
    public String effort = "default";

    @JkDoc("Minimum bug priority to report: low, medium, or high. 'low' reports everything; 'high' reports only the most severe bugs.")
    @JkSuggest({"low", "medium", "high"})
    public String reportLevel = "medium";

    @JkDoc("Path to an XML exclude filter file. See https://spotbugs.readthedocs.io/en/stable/filter.html")
    public String excludeFilterFile;

    @JkDoc("If true, generate an HTML report under jeka-output/spotbugs-report/spotbugs.html.")
    public boolean htmlReport = true;

    @JkDoc("If true, generate an XML report under jeka-output/spotbugs-report/spotbugs.xml.")
    public boolean xmlReport = true;

    @JkDoc("If true, fail the build when SpotBugs finds any bugs.")
    public boolean failOnBugs = false;

    @JkDoc("If true, configure ProjectKBean to run SpotBugs automatically after compilation.")
    public boolean configureProject = true;

    @JkDoc("Version of SpotBugs to use.")
    @JkDepSuggest(versionOnly = true, hint = "com.github.spotbugs:spotbugs")
    public String spotbugsVersion = JkSpotBugs.DEFAULT_VERSION;

    @JkDoc("Run SpotBugs analysis on the compiled production classes of the project.")
    public void run() {
        JkProject project = load(ProjectKBean.class).project;
        createSpotBugs(project).runOn(project);
    }

    @JkPostInit
    private void postInit(ProjectKBean projectKBean) {
        if (!configureProject) {
            return;
        }
        JkProject project = projectKBean.project;
        project.compilation.postCompileActions.append("spotbugs",
                () -> createSpotBugs(project).runOn(project));
    }

    private JkSpotBugs createSpotBugs(JkProject project) {
        JkSpotBugs spotBugs = JkSpotBugs.of(project.dependencyResolver, spotbugsVersion)
                .setEffort(effort)
                .setReportLevel(reportLevel)
                .setHtmlReport(htmlReport)
                .setXmlReport(xmlReport)
                .setFailOnBugs(failOnBugs);
        if (!JkUtilsString.isBlank(excludeFilterFile)) {
            spotBugs.setExcludeFilterFile(Paths.get(excludeFilterFile));
        }
        return spotBugs;
    }

}
