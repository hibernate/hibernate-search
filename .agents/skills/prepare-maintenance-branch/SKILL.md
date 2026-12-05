---
name: prepare-maintenance-branch
description: Prepare local Hibernate Search maintenance branch and main-side commits after Jenkins tags a new release series from main. Use for a branch cut from a Final, CR, Beta, or Alpha tag.
---

# Prepare a Hibernate Search maintenance branch

Prepare local branches and commits for review. The maintainer publishes the branch
and handles remote setup. See [MAINTAINERS.md](../../../MAINTAINERS.md) for the
release workflow.

## Identify the cut

- Use the release tag supplied by the maintainer. The maintenance branch is named
  `major.minor`. Confirm the intended next development series, which may have a
  different major version.
- Fetch the tag and `main` from the canonical Hibernate Search remote. Verify that
  the tagged commit is an ancestor of upstream `main`, the tagged root POM version
  matches the tag, and the upstream root POM has the intended next-series
  snapshot. If Jenkins left `main` on the outgoing series, confirm the intended
  version transition with the maintainer before preparing the main-side changes.
- Check for the maintenance branch locally and on the canonical remote. If it
  exists, inspect its history and establish whether the request is a continuation
  of that cut. For a published cut, start a local follow-up branch at the
  upstream maintenance tip and apply only the missing changes. Preserve existing
  refs and use clean worktrees based on the verified commits.

## Prepare the maintenance branch

1. Create the local `major.minor` branch at the tagged release commit. After a
   `major.minor.0.Final` cut, use `major.minor.1-SNAPSHOT`. After a
   `major.minor.0.CR*`, `.Beta*`, or `.Alpha*` cut, use
   `major.minor.0-SNAPSHOT`.
2. Run [update-version.sh](https://github.com/hibernate/hibernate-release-scripts/blob/main/update-version.sh)
   from a local checkout of the shared release scripts. For example, from a clean
   maintenance worktree for an `8.4.0.Final` cut:

   ```bash
   WORKSPACE="$PWD" /path/to/hibernate-release-scripts/update-version.sh \
     -m "Switch to 8.4.1-SNAPSHOT" search 8.4.1-SNAPSHOT
   ```

   The script updates the Maven reactor and creates a commit with
   `git commit -a`. Before running it, verify that the worktree and index
   contain only the intended branch state.
3. For a Final cut, enable `RELEASE_ON_SCHEDULE`, the `FULLY_AUTOMATIC` parameter,
   and its validation stage in
   [ci/release/Jenkinsfile](../../../ci/release/Jenkinsfile). For a prerelease
   cut, keep scheduled and fully automatic releases disabled. Commit any
   Jenkinsfile changes locally.
4. Retain the outgoing series' migration and What's New guides. Check that the
   root POM's `version.org.hibernate.search.previous-stable` points to the
   latest Final of the preceding series. Commit any baseline correction locally.
5. Review the manual update choices and matrix in
   [dependency-update-build.yaml](../../../.github/workflows/dependency-update-build.yaml)
   for the new series. Keep the branch's ORM compatibility job and the Lucene
   patch-update jobs for the Lucene lines backed by that branch's Maven
   properties. Remove the Elasticsearch snapshot jobs and any Lucene jobs that
   track a future minor or major release from both the manual choices and the
   matrix. For each retained Lucene update, check the configured Maven property
   for its major and minor version. In the
   matching `ci/dependency-update/rules-<job>.xml` file, restrict the allowed
   versions to that major and minor line. For example, Search `8.4` uses
   `(?!9\.12\.).*` for Lucene `9.12.x` and `(?!10\.4\.).*` for
   Lucene `10.4.x`. The update script passes these rules to the Maven Versions
   Plugin when selecting snapshots. Remove
   [dependency-update-weekly.yaml](../../../.github/workflows/dependency-update-weekly.yaml)
   from the maintenance branch. Set the branch's ORM selector in
   [orm-compatibility.yaml](../../../.github/workflows/orm-compatibility.yaml).
   The workflow accepts dispatches from Hibernate ORM and uses the Search
   branch's build definition. Retire the series' Search Jenkins dependency-update
   job once ORM has fully migrated to GitHub Actions dispatches.

## Prepare main

- Base the changes on the updated upstream `main` and prepare a local branch
  for review. Compare both guides with the cut tag to identify outgoing notes
  and retain any incoming-series content:
  - [Migration guide](../../../documentation/src/main/asciidoc/migration/index.adoc).
    Keep the document attributes, introduction, and reusable section scaffolding.
    Check that any retained requirements text applies to the incoming series.
  - [What's New](../../../documentation/src/main/asciidoc/public/whats-new/index.adoc).
    Keep the title and attributes, and retain or add known incoming-series
    highlights. Remove entries specific to the outgoing series.
- Set `version.org.hibernate.search.previous-stable` to the latest Final of the
  outgoing series once available. Until then, keep tracking the existing baseline
  series, updating it to that series' latest Final, and report the deferred
  series switch. This property controls the migration guide's source series
  and the japicmp comparison.
- Add the maintenance branch to the dispatch matrix in
  [.github/workflows/nightly-dispatch.yml](../../../.github/workflows/nightly-dispatch.yml) if it is
  missing. Preserve existing matrix entries.
- Keep the weekly dependency-update workflow and the ORM dispatch entry point on
  `main`. GitHub uses the default-branch dispatch entry point to make the workflow
  available for calls targeting maintenance refs.
- Add a Maven entry for the new branch in
  [.github/dependabot.yml](../../../.github/dependabot.yml). Copy the Maven
  configuration for the series, preserve its groups and exclusions, and set
  `target-branch` and the matching `[major.minor] ` commit prefix. Add the
  wildcard ignore rule for major and minor updates used by the other
  maintenance branches.
- Add a matching patch-only Docker entry for `/build/container/search-backend`
  so Dependabot proposes Elasticsearch and OpenSearch test image updates.
  When reviewing those updates, check whether the Maven test-version properties
  and both OpenSearch Dockerfiles need to move together.
- Commit the main-side changes locally.

## Verify the prepared commits

- Confirm the tag is the parent of the first new maintenance commit for a fresh
  cut. Review each diff against its verified base, checking the reactor versions,
  release scheduling settings, nightly matrix entry, Dependabot target, and the
  dependency-update choices, Lucene patch ranges, and ORM selector for the new
  branch.
- When the build environment supports it, build the HTML documentation in each
  worktree with `./mvnw clean install -pl documentation -am -DskipTests -DskipITs`.
  Check the rendered series labels and verify that the maintenance guides retain
  their release notes.
- Report the branch names, local commit IDs, verification results, and any
  deferred baseline update.
