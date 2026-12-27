# Contributing to Slotbot

Slotbot is released under the AGPL-3.0 license. If you would like to contribute something, or want to hack on the code
this document should help you get started.

## Using GitHub Issues

We use GitHub issues to track bugs and enhancements.
If you have a general usage question please ask on the [Discord](https://discord.gg/HSkgZNhfNK).

If you are reporting a bug, please help to speed up problem diagnosis by providing as much information as possible.

## Reporting Security Vulnerabilities

Details in [SECURITY](SECURITY.md).

## Code Conventions and Housekeeping

None of these is essential for a pull request, but they will all help. They can also be added after the original pull
request but before a merge.

- Make sure all new `.java` files have a Javadoc class comment with at least an `@author` tag identifying you, and
  preferably at least a paragraph on what the class is for.
- Add yourself as an `@author` to the `.java` files that you modify substantially (more than cosmetic changes).
- Add some Javadocs.
- A few unit tests would help a lot as well -- someone has to do it.
- If no-one else is using your branch, please rebase it against the current develop branch (or other target branch in
  the project).
- When writing a commit message please
  follow [these conventions](https://tbaggery.com/2008/04/19/a-note-about-git-commit-messages.html).

## Contributing workflow

- Decide on what you want to contribute.
- If you want to implement a new feature, discuss it with the [codeowners](.github/CODEOWNERS) (preferably via Discord)
  before you start coding.
- After finalizing the issue details, you can start working on the code.
- Get a code review and fix any issues that the maintainers find.
- If you can't finish your task, or change your mind - that's fine! Just let us know in the GitHub issue that you
  created in the first step of this process. The Slotbot community is friendly - we won't judge or question you if you
  decide to cancel your submission.
- Your PR is merged. You are awesome ❤️!

## Working with the Code

- Fork the repository, then clone or download your fork.
- Fill in the `application.properties`
  - spring.datasource with your database credentials (tested with PostgreSQL)
  - Create a new Discord application and bot at https://discord.com/developers/applications
  - Add the bot token, client id and client secret
- Run the main method in the SlotbotApplication class.
- Invite the bot to your server with the following link: https://discord.com/oauth2/authorize?client_id=YOUR_CLIENT_ID&permissions=275146435584&scope=bot%20applications.commands

Before opening a pull request, run `./mvnw verify` (the same build as the CI).

### Updating Dependencies

Most dependencies and plugins are managed by the Spring Boot parent (`spring-boot-starter-parent`). Don't set versions
for them in `pom.xml`; update the parent instead. The release notes of a Spring Boot version list the dependency upgrades
(Spring Framework, Spring Security, Hibernate, Jackson, ...). For a new minor or major version, also read the
[release notes in the Spring Boot wiki](https://github.com/spring-projects/spring-boot/wiki).

Every other dependency or plugin has a version property in `<properties>` with a comment above it that links to its
release notes. Keep that link working and add one for every new property. Only stable releases are used. List the
available updates with:

```bash
./mvnw versions:display-parent-updates versions:display-property-updates -Dmaven.version.ignore='(?i).*-(alpha|beta|m|rc|cr|snapshot)[.-]?\d*'
```

Java follows the newest LTS version: `maven.compiler.release` in `pom.xml` and `java-version` in
`.github/workflows/maven.yml`. The CI picks up the newest release of that version on its own.

```bash
curl -fsSL https://api.adoptium.net/v3/info/available_releases | jq .most_recent_lts
```

Maven runs through the Maven Wrapper (`mvnw`), which pins the Maven version and the checksums of its download in
`.mvn/wrapper/maven-wrapper.properties`. Both follow their newest stable release:

```bash
curl -fsSL https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/maven-metadata.xml | grep -oE '<version>[0-9.]+</version>' | grep -oE '[0-9.]+' | sort -V | tail -1
curl -fsSL https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/maven-metadata.xml | grep -oE '<version>[0-9.]+</version>' | grep -oE '[0-9.]+' | sort -V | tail -1
```

Update both with the `wrapper` goal, which also regenerates `mvnw` and `mvnw.cmd` and removes the old checksums. Then
`lockdown` records the checksums of the new distribution:

```bash
./mvnw org.apache.maven.plugins:maven-wrapper-plugin:<wrapper-version>:wrapper -Dtype=only-script -Dmaven=<maven-version>
./mvnw org.apache.maven.plugins:maven-wrapper-plugin:<wrapper-version>:lockdown
```

GitHub Actions in `.github/workflows` are pinned to the commit of a release, with the version in a comment behind it.
Resolve the commit of the latest release with:

```bash
gh api "repos/<repo>/commits/$(gh api 'repos/<repo>/releases/latest' -q .tag_name)" -q .sha
```
