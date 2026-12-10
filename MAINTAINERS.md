Guide for maintainers of Hibernate Search
====

This guide is intended for maintainers of Hibernate Search,
i.e. anybody with direct push access to the git repository.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## <a id="ci"></a> Continuous integration

Continuous integration happens on GitHub Actions,
using [RunsOn Fleet](https://runs-on.com/) for self-hosted runners.

Below is a list of all notable workflows/jobs.

### Main pipeline

https://github.com/hibernate/hibernate-search/actions/workflows/ci.yml

This workflow takes care of:

* Primary branch builds
* Pull request builds

It is generally triggered on push or pull request.

See [.github/workflows/ci.yml](.github/workflows/ci.yml)
and [.github/workflows/build.yml](.github/workflows/build.yml) for the workflow definitions.

This workflow executes the build in a default environment, at the very least.
For primary branches, it may also re-execute the same build in different environments:

* Newer JDKs (use the `jdk` PR label for all nightly JDKs, or `jdk-<version>` for one)
* Different database vendors (PostgreSQL, Oracle, ...)
* Different versions of Elasticsearch/OpenSearch

See [CONTRIBUTING.md](CONTRIBUTING.md#building-from-source)
for information about how to execute similar builds from the commandline.

### Nightly pipeline

https://github.com/hibernate/hibernate-search/actions/workflows/nightly.yml

Nightly CI runs the branch's additional database, JDK and Elasticsearch/OpenSearch
compatibility tests and builds the PDF documentation. These jobs use GitHub-hosted
runners. To run one branch manually, select it in the Nightly workflow in GitHub Actions.

The dispatcher on `main` creates a matrix entry for each branch in `NIGHTLY_BRANCHES`.
Sunday through Friday, each entry queues its branch's nightly workflow only if the tip
commit's committer date is within the past 24 hours. Saturday and manual dispatches
queue every listed branch. Within each nightly, the reproducibility check applies
its own 14-day activity window.

See [.github/workflows/nightly.yml](.github/workflows/nightly.yml)
and [.github/workflows/build.yml](.github/workflows/build.yml) for the branch's test matrix and build jobs.

#### Onboarding a branch to nightly CI

1. On the target branch, make sure `.github/workflows/nightly.yml` accepts manual
   dispatch and its matrix covers the versions that branch supports.
2. Once the branch is ready, add its name to `NIGHTLY_BRANCHES` at the top of the
   [nightly dispatcher on main](https://github.com/hibernate/hibernate-search/blob/main/.github/workflows/nightly-dispatch.yml).

### AWS Elasticsearch/OpenSearch Service tests

https://ci.hibernate.org/job/hibernate-search/

Integration tests against real AWS Elasticsearch/OpenSearch Service endpoints
still run on Jenkins, because they require locked AWS resources and credentials
managed by the Jenkins infrastructure.

These tests run after merge to primary branches only (not on pull requests).

See [Jenkinsfile](Jenkinsfile) for the job definition.

### Publishing

See [Releasing](#releasing) and the [shared publishing guide](https://github.com/hibernate/.github/blob/main/PUBLISHING.md).

### Dependency update pipeline

https://ci.hibernate.org/job/hibernate-search-dependency-update/

This job builds and tests Hibernate Search against updated versions of dependencies,
for example newer versions of Hibernate ORM.

See [ci/dependency-update/Jenkinsfile](ci/dependency-update/Jenkinsfile) for the job definition,
or to configure which dependency updates are tested exactly.

In some cases where the upgrade requires changes to the Hibernate Search source code,
this job may automatically merge a branch before running the build.
By convention, such a branch will be named `wip/<base-branch>-dependency-update-<update-name>`,
e.g. `wip/main-dependency-update-orm6.1`.

Note you can test dependency updates locally by calling the script `ci/dependency-update/perform-update.sh`.
First, make sure to have all the necessary artifacts in your local Maven repository:

```shell
./mvnw clean install -Pdist -DskipTests -DskipITs
```

Then update the dependencies and apply necessary patches to tests with this command:

```shell
ci/dependency-update/perform-update.sh orm6.2 version.org.hibernate.orm
```

Or if you're on a feature branch and want to apply patches of another, primary branch (here the main branch):

```shell
BRANCH_NAME=main ci/dependency-update/perform-update.sh orm6.2 version.org.hibernate.orm
```

After applying the update, you can easily run all tests that rely on a particular module with this command:

```shell
./mvnw clean verify -Pdependency-update -Pdist -pl $(./ci/list-dependent-integration-tests.sh hibernate-search-mapper-orm)
```

### Performance pipeline

https://ci.hibernate.org/job/hibernate-search-performance/

A few jobs are hosted there, but they are not run regularly,
have not been kept up-to-date, and might need a refresh.

## <a id="releasing"></a> Releasing

### Preparing the release

In any case:

* Check that everything has been pushed to the upstream repository.
* Check that the CI jobs for the branch you want to release are green:
  * Check the [main CI workflow](https://github.com/hibernate/hibernate-search/actions/workflows/ci.yml).
  * Check the [nightly CI workflow](https://github.com/hibernate/hibernate-search/actions/workflows/nightly.yml).
  In particular to make sure that the build is reproducible.
  * Check the [dependency update CI job](https://ci.hibernate.org/view/Search/job/hibernate-search-dependency-update/).
  Not as important as the previous two jobs, but it's always good to double-check that there are no issues with ORM updates. 
* Check Jira:
  * Check there are no outstanding issues assigned to the release.
  * Check there are no resolved/closed issues in the current `*-backlog` "version";
    if there are, you might want to assign them to your release.

**If it is a new major or minor release**:

* Check that the migration and What's New guides cover the series being released.
  After cutting a maintenance branch, reset the guides on `main` for the incoming series.

**If it's a `.CR` or `.Final` release**:

* Check that the [migration guide](documentation/src/main/asciidoc/migration/index.adoc) is up to date.
  In particular, check the git history for API/SPI changes
  and document them in the migration guide.

If you **added a new Maven module** that should be included in the distribution,
**check that it has been included in the distribution** (javadoc and ZIP distribution):

* `mvn clean install -Pdocumentation-pdf,dist -DskipTests -DskipITs`
* Check the distribution package as built by Maven (`distribution/target/hibernate-search-<version>-dist`).
  In particular, check the jar files in the subdirectories:
  * `lib/required`
  * `lib/optional`
  * `lib/provided`

  They should contain the appropriate dependencies, without duplicates.
  The creation of these directories is driven by the assembly plugin (`distribution/src/main/assembly/dist.xml`)
  which is very specific and might break with the inclusion of new dependencies.

### Performing the release

Once you trigger the CI job, it automatically pushes artifacts to the
[Maven Central](https://central.sonatype.com/) and the documentation to [docs.hibernate.org](https://docs.hibernate.org/search/).

* Transfer the released issues in JIRA to the "Closed state":
  * Go to [the list of releases](https://hibernate.atlassian.net/projects/HSEARCH?selectedItem=com.atlassian.jira.jira-projects-plugin%3Arelease-page)
  * Select the version to release.
  * Click the link "View in Issue Navigator" on the top right corner of the list.
  * Click the button with three dots on the top right corner of the screen and click "Bulk update all XX issues".
  * Use the "Transition" action to transition your issues from "Resolved" to "Closed".
* Release the version on JIRA:
  * Go to [the list of releases](https://hibernate.atlassian.net/projects/HSEARCH?selectedItem=com.atlassian.jira.jira-projects-plugin%3Arelease-page)
  * Click "Release" next to the version to release.
* Do *not* update the repository (in particular changelog.md and README.md), 
  the release job does it for you.
Open [Publish release or snapshot](https://github.com/hibernate/hibernate-search/actions/workflows/publish.yml),
select the branch, choose **Release**, and enter the version. Select **Dry run** to rehearse the release.
Follow the link in the run summary for publishing progress. See the [shared publishing guide](https://github.com/hibernate/.github/blob/main/PUBLISHING.md) for scheduling and recovery.


### Announcing the release

* Update [hibernate.org](https://github.com/hibernate/hibernate.org):
  * If it is a new major or minor release, add a `_data/projects/search/releases/series.yml` file
    and a `search/releases/<version>/index.adoc` file.
  * Add a new YAML release file to `_data/projects/search/releases`.
  * Depending on which series you want to have displayed,
    make sure to adjust the `end-of-life`/`displayed` flag of the `series.yml` file of the old series.
  * Push to the production branch.
* Blog about release on [in.relation.to](https://github.com/hibernate/in.relation.to).
  Make sure to use the tags "Hibernate Search" and "Releases" for the blog entry.
* Send an email to hibernate-announce and CC hibernate-dev.
* Tweet about the release via the @Hibernate account.
  Try to engage with the Elasticsearch/Lucene community or other communities depending on the release highlights.

### Updating depending projects

If you just released the latest stable, you will need to update other projects:

* Approve and merge automatic updates that dependabot will send (it might take ~24h):
  * In the [test case templates](https://github.com/hibernate/hibernate-test-case-templates/tree/main/search).
  * In the [demos](https://github.com/hibernate/hibernate-demos/tree/main/hibernate-search).
* **If it's a `.Final` release**, upgrade the Hibernate Search dependency manually:
  * In the [Quarkus BOM](https://github.com/quarkusio/quarkus/blob/main/bom/application/pom.xml).
  * In the [WildFly root POM](https://github.com/wildfly/wildfly/blob/main/pom.xml).
  * In any other relevant project.

### Updating Hibernate Search

In any case:

* Keep the `version.org.hibernate.search.previous-stable` property in the root POM up to date
  on all actively developed branches.
  Use the latest Final in the preceding series. If that series has yet to
  reach Final, use the latest Final in the series that the baseline currently tracks.

### Preparing a maintenance branch

Release the outgoing series from `main` and verify the next development version before branching.

Use the [prepare-maintenance-branch skill](.agents/skills/prepare-maintenance-branch/SKILL.md)
to prepare local commits for both branches.

* Create the `major.minor` branch at the tagged release commit. Use
  [update-version.sh](https://github.com/hibernate/hibernate-release-scripts/blob/main/update-version.sh)
  from a clean worktree to set and commit the next snapshot. For an
  `8.4.0.Final` cut, use `8.4.1-SNAPSHOT`. For an `8.4.0` CR, Beta, or Alpha cut,
  use `8.4.0-SNAPSHOT`.
* Keep both series guides on the maintenance branch. See the [shared publishing guide](https://github.com/hibernate/.github/blob/main/PUBLISHING.md) before enabling scheduled patch releases.
* On the updated `main`, reset the migration and What's New guides for the
  incoming series. Update `version.org.hibernate.search.previous-stable` when the
  outgoing series has a Final. Add the maintenance branch to the
  [nightly branch list](#onboarding-a-branch-to-nightly-ci) and the patch-only
  Dependabot configuration for Maven dependencies and Elasticsearch and OpenSearch test images.

When publishing the branch, ensure
[GitHub branch protection](https://github.com/hibernate/hibernate-search/settings/branches/)
covers it.
