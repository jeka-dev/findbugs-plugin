# FindBugs / SpotBugs Plugin for JeKa

[![Build](https://img.shields.io/github/actions/workflow/status/jeka-dev/findbugs-plugin/main.yml?branch=master)](https://github.com/jeka-dev/findbugs-plugin/actions/workflows/main.yml)
[![Maven Central](https://img.shields.io/maven-central/v/dev.jeka/findbugs-plugin)](https://central.sonatype.com/artifact/dev.jeka/findbugs-plugin)
[![JeKa](https://img.shields.io/badge/JeKa-0.11.77-blue)](https://jeka.dev)
[![License](https://img.shields.io/github/license/jeka-dev/findbugs-plugin)](LICENSE)

A JeKa plugin for running [SpotBugs](https://spotbugs.github.io/) static analysis on compiled Java bytecode.

SpotBugs is the actively maintained successor to FindBugs. It scans compiled `.class` files for
common bugs such as null-pointer dereferences, resource leaks and incorrect API usage.

*This plugin requires JeKa 0.11.77 or greater. Tested with JeKa 0.11.77.*

## Add to Your Project

Add the plugin to your `jeka.properties`:

```properties
jeka.classpath=dev.jeka:findbugs-plugin:0.11.77-0
@findbugs=on
```

With the default settings, SpotBugs will run automatically after every compilation
(`jeka project: pack`) and write reports to `jeka-output/spotbugs-report/`.

## Configuration Example

```properties
jeka.classpath=dev.jeka:findbugs-plugin:0.11.77-0

@project=on
@findbugs=on

# Optional properties
@findbugs.effort=default          # min | default | max
@findbugs.reportLevel=medium      # low | medium | high
@findbugs.htmlReport=true
@findbugs.xmlReport=true
@findbugs.failOnBugs=false
# @findbugs.excludeFilterFile=spotbugs-exclude.xml
# @findbugs.spotbugsVersion=4.10.5
```

Run the analysis explicitly:

```
jeka findbugs: run
```

Or let it run automatically as part of a full build:

```
jeka project: pack
```

## KBean Reference

**Post-initialises:**

| KBean        | Description                                                 |
|--------------|-------------------------------------------------------------|
| ProjectKBean | Registers SpotBugs as a post-compile action on the project. |

**Fields:**

| Field                      | Type    | Default   | Description                                                                                              |
|----------------------------|---------|-----------|----------------------------------------------------------------------------------------------------------|
| effort                     | String  | default   | Analysis effort level: `min`, `default`, or `max`.                                                      |
| reportLevel                | String  | medium    | Minimum bug priority to report: `low`, `medium`, or `high`.                                              |
| excludeFilterFile          | String  |           | Path to an XML exclude filter file. See [SpotBugs filter docs](https://spotbugs.readthedocs.io/en/stable/filter.html). |
| htmlReport                 | boolean | true      | Generate an HTML report at `jeka-output/spotbugs-report/spotbugs.html`.                                  |
| xmlReport                  | boolean | true      | Generate an XML report at `jeka-output/spotbugs-report/spotbugs.xml`.                                    |
| failOnBugs                 | boolean | false     | Fail the build if SpotBugs finds any bugs.                                                               |
| configureProject           | boolean | true      | Register SpotBugs as a post-compile action on ProjectKBean automatically.                                |
| spotbugsVersion            | String  | 4.10.5    | SpotBugs version to use.                                                                                 |

**Commands:**

| Command | Description                                                      |
|---------|------------------------------------------------------------------|
| run     | Run SpotBugs analysis on the compiled production classes.         |

## Programmatic Usage

Use the `JkSpotBugs` class to configure and run SpotBugs directly:

```java
JkProject project = myProject();

JkSpotBugs.of(project.dependencyResolver, "4.10.5")
    .setEffort("max")
    .setReportLevel("low")
    .setFailOnBugs(true)
    .runOn(project);
```

## Exclude Filter File

Create a `spotbugs-exclude.xml` file to suppress specific bug patterns:

```xml
<FindBugsFilter>
  <Match>
    <!-- Suppress all bugs in generated code -->
    <Class name="~.*\$.*" />
  </Match>
  <Match>
    <!-- Suppress specific bug type -->
    <Bug pattern="NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE" />
  </Match>
</FindBugsFilter>
```

Then reference it:

```properties
@findbugs.excludeFilterFile=spotbugs-exclude.xml
```
