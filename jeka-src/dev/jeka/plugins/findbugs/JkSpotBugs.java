package dev.jeka.plugins.findbugs;

import dev.jeka.core.api.depmanagement.JkDepSuggest;
import dev.jeka.core.api.depmanagement.JkRepo;
import dev.jeka.core.api.depmanagement.resolution.JkDependencyResolver;
import dev.jeka.core.api.depmanagement.resolution.JkResolveResult;
import dev.jeka.core.api.file.JkPathSequence;
import dev.jeka.core.api.java.JkJavaProcess;
import dev.jeka.core.api.project.JkProject;
import dev.jeka.core.api.system.JkLog;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Provides a fluent API to run SpotBugs static analysis on compiled Java bytecode.
 * <p>
 * SpotBugs is the actively maintained successor to FindBugs.
 * See <a href="https://spotbugs.readthedocs.io/">SpotBugs documentation</a>.
 */
public final class JkSpotBugs {

    /** Default SpotBugs version used when none is specified. */
    public static final String DEFAULT_VERSION = "4.10.5";

    /** Relative path (from the project output dir) of the SpotBugs report directory. */
    public static final String REPORT_RELATIVE_PATH = "spotbugs-report";

    private static final String SPOTBUGS_MAIN = "edu.umd.cs.findbugs.FindBugs2";

    private final JkDependencyResolver dependencyResolver;

    private final String version;

    private String effort = "default";

    private String reportLevel = "medium";

    private boolean htmlReport = true;

    private boolean xmlReport = true;

    private boolean failOnBugs = false;

    private Path excludeFilterFile;

    private JkSpotBugs(JkDependencyResolver dependencyResolver, String version) {
        this.dependencyResolver = dependencyResolver;
        this.version = version;
    }

    /**
     * Creates a {@link JkSpotBugs} instance using the specified dependency resolver and SpotBugs version.
     */
    public static JkSpotBugs of(JkDependencyResolver dependencyResolver,
                                @JkDepSuggest(versionOnly = true, hint = "com.github.spotbugs:spotbugs")
                                String version) {
        return new JkSpotBugs(dependencyResolver, version);
    }

    /**
     * Creates a {@link JkSpotBugs} instance using Maven Central and the specified version.
     */
    public static JkSpotBugs of(
            @JkDepSuggest(versionOnly = true, hint = "com.github.spotbugs:spotbugs") String version) {
        return of(JkDependencyResolver.of(JkRepo.ofMavenCentral().toSet()), version);
    }

    /**
     * Creates a {@link JkSpotBugs} instance using Maven Central and the default version.
     *
     * @see #DEFAULT_VERSION
     */
    public static JkSpotBugs of() {
        return of(DEFAULT_VERSION);
    }

    /**
     * Sets the analysis effort level: {@code min}, {@code default}, or {@code max}.
     * Higher effort produces more accurate results but takes more time.
     */
    public JkSpotBugs setEffort(String effort) {
        this.effort = effort;
        return this;
    }

    /**
     * Sets the minimum bug priority to report: {@code low}, {@code medium}, or {@code high}.
     * {@code low} reports all bugs; {@code high} reports only the most severe ones.
     */
    public JkSpotBugs setReportLevel(String reportLevel) {
        this.reportLevel = reportLevel;
        return this;
    }

    /**
     * If {@code true}, generates an HTML report at {@code <reportDir>/spotbugs.html}.
     */
    public JkSpotBugs setHtmlReport(boolean htmlReport) {
        this.htmlReport = htmlReport;
        return this;
    }

    /**
     * If {@code true}, generates an XML report at {@code <reportDir>/spotbugs.xml}.
     */
    public JkSpotBugs setXmlReport(boolean xmlReport) {
        this.xmlReport = xmlReport;
        return this;
    }

    /**
     * If {@code true}, the build fails when SpotBugs finds any bugs.
     */
    public JkSpotBugs setFailOnBugs(boolean failOnBugs) {
        this.failOnBugs = failOnBugs;
        return this;
    }

    /**
     * Sets the path to an XML exclude filter file.
     * See <a href="https://spotbugs.readthedocs.io/en/stable/filter.html">SpotBugs filter documentation</a>.
     */
    public JkSpotBugs setExcludeFilterFile(Path excludeFilterFile) {
        this.excludeFilterFile = excludeFilterFile;
        return this;
    }

    /**
     * Runs SpotBugs on the production compiled classes of the specified project.
     * Reports are written to {@code <project.outputDir>/spotbugs-report/}.
     */
    public void runOn(JkProject project) {
        Path classDir = project.compilation.layout.getClassDirPath();
        Path reportDir = project.getOutputDir().resolve(REPORT_RELATIVE_PATH);
        run(classDir, reportDir);
    }

    /**
     * Runs SpotBugs on the specified class directory and writes reports to {@code reportDir}.
     * <p>
     * When both HTML and XML reports are requested, SpotBugs is invoked twice (once per format).
     *
     * @param classDir  the directory containing compiled {@code .class} files to analyse
     * @param reportDir the directory where reports will be written
     */
    public void run(Path classDir, Path reportDir) {
        if (!Files.exists(classDir)) {
            JkLog.warn("SpotBugs: class directory not found: %s — analysis skipped.", classDir);
            return;
        }

        // Resolve SpotBugs and all its transitive dependencies
        JkLog.verbose("Resolving SpotBugs %s ...", version);
        JkResolveResult resolveResult = dependencyResolver.resolve(
                "com.github.spotbugs:spotbugs:" + version);
        JkPathSequence cp = resolveResult.getFiles();

        try {
            Files.createDirectories(reportDir);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        JkLog.info("Running SpotBugs on %s ...", classDir);

        boolean bugsFound = false;

        if (xmlReport) {
            Path xmlFile = reportDir.resolve("spotbugs.xml");
            bugsFound = execSpotBugs(cp, "-xml", xmlFile, classDir) || bugsFound;
            if (Files.exists(xmlFile)) {
                JkLog.info("SpotBugs XML report: %s", xmlFile);
            }
        }
        if (htmlReport) {
            Path htmlFile = reportDir.resolve("spotbugs.html");
            execSpotBugs(cp, "-html", htmlFile, classDir);
            if (Files.exists(htmlFile)) {
                JkLog.info("SpotBugs HTML report: %s", htmlFile);
            }
        }

        if (!xmlReport && !htmlReport) {
            // No output format requested — run analysis without report output
            execSpotBugs(cp, null, null, classDir);
        }

        if (failOnBugs && bugsFound) {
            throw new IllegalStateException(
                    "SpotBugs found bugs. See report in " + reportDir);
        }
    }

    /**
     * Runs SpotBugs once for a single output format.
     *
     * @param cp         classpath containing SpotBugs and its dependencies
     * @param formatFlag output format flag, e.g. {@code "-xml"} or {@code "-html"}, or {@code null}
     * @param outputFile file to write the report to, or {@code null}
     * @param classDir   compiled class directory to analyse
     * @return {@code true} if SpotBugs exited with a non-zero exit code (bugs found when {@code -exitcode} is set)
     */
    private boolean execSpotBugs(JkPathSequence cp, String formatFlag, Path outputFile, Path classDir) {
        List<String> args = new ArrayList<>();
        args.add("-effort:" + effort);
        args.add("-" + reportLevel);  // -low, -medium, or -high

        if (formatFlag != null) {
            args.add(formatFlag);
            if (outputFile != null) {
                args.add("-output");
                args.add(outputFile.toAbsolutePath().toString());
            }
        }

        if (excludeFilterFile != null) {
            args.add("-exclude");
            args.add(excludeFilterFile.toAbsolutePath().toString());
        }

        if (failOnBugs) {
            args.add("-exitcode");
        }

        args.add(classDir.toAbsolutePath().toString());

        int exitCode = JkJavaProcess.ofJava(SPOTBUGS_MAIN)
                .setClasspath(cp)
                .setFailOnError(false)
                .setLogCommand(JkLog.isVerbose())
                .addParams(args)
                .exec()
                .getExitCode();

        return exitCode != 0;
    }
}
