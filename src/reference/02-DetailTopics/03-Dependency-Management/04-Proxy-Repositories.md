---
out: Proxy-Repositories.html
---

  [Launcher-Configuration]: Launcher-Configuration.html

Proxy Repositories
------------------

It's often the case that users wish to set up a maven/ivy proxy
repository inside their corporate firewall, and have developer sbt
instances resolve artifacts through such a proxy. Let's detail what
exact changes must be made for this to work.

### Overview

The situation arises when many developers inside an organization are
attempting to resolve artifacts. Each developer's machine will hit the
internet and download an artifact, regardless of whether or not another
on the team has already done so. Proxy repositories provide a single
point of remote download for an organization. In addition to control and
security concerns, Proxy repositories are primarily important for
increased speed across a team.

![image](files/proxy-cloud-setup.png)

There are many good proxy repository solutions out there:

-   [JFrog Artifactory Open Source](https://jfrog.com/open-source/)
-   [JFrog Artifactory Pro](https://jfrog.com/artifactory/)
-   [Sonatype Nexus Repository Manager](http://www.sonatype.org/nexus/)
-   [Apache Archiva](https://archiva.apache.org/)
-   [CloudRepo](https://www.cloudrepo.io)

Once you have a proxy repository installed and configured, then it's
time to configure sbt for your needs. Read the note at the bottom about
proxy issues with ivy repositories.

### sbt Configuration

The repository-list approach described below requires configuration in
two places: the `~/.sbt/repositories` file and the launcher script. If
you want to route selected repositories through mirrors while keeping
the build's resolver list unchanged, see [Mirroring selected
repositories with Coursier](#mirroring-selected-repositories-with-coursier).

### Mirroring selected repositories with Coursier

Coursier applies mirror rules to matching repositories during resolution.
This lets you route selected repositories through mirrors without changing
the `resolvers` setting.

Create a `mirror.properties` file with a mapping such as:

```
central.from=https://repo1.maven.org/maven2
central.to=https://nexus.example.com/repository/maven-central
central.type=maven
```

The mirror name (`central` above) is arbitrary. The `.from` value can
contain multiple repository URLs separated by semicolons. Use `maven` to
match a Maven repository root, or `tree` to replace a URL prefix while
preserving the rest of the path. In `mirror.properties`, the type defaults
to `tree` if `.type` is omitted.

By default, Coursier looks for `mirror.properties` in its platform-specific
configuration and preference directories:

- Linux: `~/.config/coursier` (or `$XDG_CONFIG_HOME/coursier` if
  `XDG_CONFIG_HOME` is set)
- macOS: `~/Library/Application Support/Coursier` and
  `~/Library/Preferences/Coursier`
- Windows: `%APPDATA%\Coursier\config`

See the [`ProjectDirectories` path table in the directories-jvm
documentation](https://github.com/dirs-dev/directories-jvm#projectdirectories)
for how these paths are derived. Set `COURSIER_CONFIG_DIR` to use a
different configuration directory when running sbt.

To select a specific mirror file, set `COURSIER_MIRRORS`:

```
COURSIER_MIRRORS=/path/to/mirror.properties sbt update
```

To add another mirror file, set `COURSIER_EXTRA_MIRRORS`:

```
COURSIER_EXTRA_MIRRORS=/path/to/extra-mirrors.properties sbt update
```

Coursier's Java property names are not recognized by sbt's shaded copy.
Its relocated property names are internal and may change, so use the
environment variables above when invoking sbt. See the
[Coursier mirror documentation](https://get-coursier.io/upcoming/reference-mirrors/)
for the complete format and configuration options.

### `~/.sbt/repositories`

The repositories file is an external configuration for the Launcher. The
exact syntax for the configuration file is detailed in the
[sbt Launcher Configuration][Launcher-Configuration].

Here's an example config:

```
[repositories]
  local
  my-ivy-proxy-releases: http://repo.company.com/ivy-releases/, [organization]/[module]/(scala_[scalaVersion]/)(sbt_[sbtVersion]/)[revision]/[type]s/[artifact](-[classifier]).[ext]
  my-maven-proxy-releases: http://repo.company.com/maven-releases/
```

This example configuration has three repositories configured for sbt.

The first resolver is `local`, and is used so that artifacts pushed
using `publishLocal` will be seen in other sbt projects.

The second resolver is `my-ivy-proxy-releases`. This repository is used
to resolve sbt *itself* from the company proxy repository, as well as
any sbt plugins that may be required. Note that the ivy resolver pattern
is important, make sure that yours matches the one shown or you may not
be able to resolve sbt plugins.

The final resolver is `my-maven-proxy-releases`. This repository is a
proxy for all standard maven repositories, including maven central.

This repositories file is all that's required to use a proxy repository.  These repositories will get included first in any sbt build, however you can add some additional configuration to force the use of the proxy repository instead of other configurations.

### Using credentials for the proxy repository

In case you need to define credentials to connect to your proxy repository, define an environment variable `SBT_CREDENTIALS` that points to the file containing your credentials:

    export SBT_CREDENTIALS="\$HOME/.ivy2/.credentials"

with file contents

```
  realm=My Nexus Repository Manager
  host=my.artifact.repo.net
  user=admin
  password=admin123
```

If the above does not work for your system, then another approach is to explicitly provide the boot credentials via:

    -Dsbt.boot.credentials="\$HOME/.ivy2/.credentials"
  
As well as add the credentials to your build file directly:

    credentials += Credentials(Path.userHome / ".ivy2" / ".credentials")
    

#### Launcher Script

The sbt launcher supports two configuration options that allow the usage
of proxy repositories. The first is the `sbt.override.build.repos`
setting and the second is the `sbt.repository.config` setting.

#### `sbt.override.build.repos`

This setting is used to specify that all sbt project added resolvers
should be ignored in favor of those configured in the `repositories`
configuration. Using this with a properly configured
`~/.sbt/repositories` file leads to only your proxy repository used for
builds.

It is specified like so:

```
-Dsbt.override.build.repos=true
```

The value defaults to false and must be explicitly enabled.

#### `sbt.repository.config`

If you are unable to create a `~/.sbt/repositories` file, due to user
permission errors or for convenience of developers, you can modify the
sbt start script directly with the following:

```
-Dsbt.repository.config=<path-to-your-repo-file>
```

This is only necessary if users do not already have their own default
repository file.

### Proxying Ivy Repositories

The most common mistake made when setting up a proxy repository for sbt
is attempting to *merge* both *maven* and *ivy* repositories into
the *same* proxy repository. While some repository managers will allow
this, it's not recommended to do so.

Even if your company does not use ivy, sbt uses a custom layout to
handle binary compatibility constraints of its own plugins. To ensure
that these are resolved correctly, simply set up two virtual/proxy
repositories, one for maven and one for ivy.

Here's an example setup:

![image](files/proxy-ivy-mvn-setup.png)

**NOTE**: If using Nexus as the proxy repository, then it is very important that you set the layout policy to
"permissive" for the proxy mapping that you create to the upstream repository
https://repo.scala-sbt.org/scalasbt/sbt-plugin-releases. If you do not, Nexus will stop short of proxying the
original request to this url and issue a HTTP 404 in its place and the dependency will not resolve.
