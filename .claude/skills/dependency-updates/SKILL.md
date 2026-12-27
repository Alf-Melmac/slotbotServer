---
name: dependency-updates
description: >
  Check for and apply dependency updates in the Slotbot backend: the Spring Boot parent, the
  versioned Maven dependencies and plugins, Java, Maven and the Maven Wrapper, and the pinned
  GitHub Actions. Use this skill whenever the user asks for outdated dependencies, wants to update,
  upgrade or bump dependencies (even a single one), asks whether an update has breaking changes,
  or mentions `versions:display-*`.
---

# Dependency updates

The project-specific rules live in `CONTRIBUTING.md`, section "Updating Dependencies". Read it
first; this skill adds the order of work and what has to happen around it. Don't copy those rules
in here: if a rule is missing or wrong, fix it in `CONTRIBUTING.md`.

The work has two phases. First research and report without touching the repo, then apply what the
user approved.

## 1. Research

1. **Maven dependencies:** run the `versions:display-parent-updates versions:display-property-updates`
   command from `CONTRIBUTING.md`. Everything that isn't a property is managed by the Spring Boot
   parent and comes with its update; don't report or override those versions on their own.
2. **Java:** compare the newest LTS version with `maven.compiler.release` in `pom.xml` and
   `java-version` in `.github/workflows/maven.yml`.
3. **Maven and the Maven Wrapper:** compare the newest stable releases with
   `.mvn/wrapper/maven-wrapper.properties` (`distributionUrl`, `wrapperVersion`).
4. **GitHub Actions:** for every `uses:` in `.github/workflows`, compare the pinned commit with the
   commit of the latest release (command in `CONTRIBUTING.md`). Only a new release is an update.
   Commits after the release aren't, so never compare with the newest commit of the default
   branch. Report the update with the release versions (e.g. v6.1.0 → v6.3.0), not only the
   commit hashes.
5. **Release notes:** for every update, read the notes of _all_ versions between current and
   latest. "Between" means by version number, not by release date: skip releases of older lines
   that come out alongside, e.g. Spring Boot 4.1.x or 3.5.x maintenance releases when going
   4.2.0 → 4.3.1. Their changes are also in the newer line. Start from the link in the comment
   above the version in `pom.xml` or `maven.yml`; for the Spring Boot parent also the wiki release
   notes of a new minor or major version, including the dependency upgrades it lists (Spring
   Framework, Spring Security, Hibernate, Jackson, ...).
   Match each change against how the project actually uses the dependency (search the imports and
   the configuration in `application.properties`). If notes for a version can't be found, say so
   instead of assuming nothing changed. Look for two kinds of changes:
   - **Changes that need action:** breaking changes, deprecations, changed behaviour of APIs or
     configuration properties we use, changed compatibility (e.g. springdoc with the Spring Boot
     version).
   - **Notable features for this project:** a new API or option that could replace our own code,
     a cast or a workaround; fixes for bugs we work around; relevant performance gains. Skip
     features that don't touch anything the project does.

   Run this step in parallel subagents, once steps 1–4 have produced the list of updates. Give
   each update with long notes or a new major or minor version its own agent (e.g. Spring Boot
   minor, JDA, Java LTS); put the small patch updates together in one agent, or read them directly
   if they are only a few lines. Agents start without context, so each brief contains:
   - the dependencies, their release notes link and the exact range (current → latest),
   - the instructions of this step,
   - that the agent only reads: no file changes, no builds,
   - the answer format, per dependency: changes that need action (with file references), notable
     features (what they would replace, file reference, link), versions without notes.

   Check every change that needs action against its note and the code before it goes into the
   report.

## 2. Report and ask

Report before changing anything:

- A table of every outdated dependency and tool (Java, Maven, wrapper and GitHub Actions
  included): current → latest, and the action (update / keep, with the reason).
- The changes that affect this project, with file references, and any code change an update
  needs.
- Notable features worth using, each with what it would replace or improve (file reference) and
  a link to its release note, PR or changelog entry. Mark them as optional, so they don't block
  the update.
- What stays as it is and why (e.g. a Java version that isn't LTS).

Then ask one question: apply all updates (the default, offered first), or name the ones to
exclude. "All" means every entry with the action "update"; entries marked "keep" and the notable
features aren't part of it.

## 3. Apply

- **Maven dependencies:** set the approved versions in `pom.xml` (the parent version and the
  properties). Update the release notes link in the comment if it moved.
- **The special cases** from `CONTRIBUTING.md` that apply: Java (`pom.xml` and the workflow),
  Maven and the wrapper (`wrapper` and `lockdown` goals), GitHub Actions (commit and version
  comment).
- Never touch `application.properties` or `logback-spring.xml`: they hold local configuration. If
  an update renames or removes a configuration property, tell the user which property to change
  instead.

## 4. Verify

- `./mvnw verify` (compiles and runs the tests). If an update breaks it and the notes or the
  error make the fix clear, fix the code; otherwise report it and ask whether to leave that update
  out.
- Look for new deprecation warnings in the compiler output that come from the update.

Report what changed, what was left out and why, and anything the user still has to do. Don't
commit unless asked.
