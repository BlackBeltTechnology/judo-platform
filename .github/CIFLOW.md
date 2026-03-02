# Development Version and Branch Handling

This document describes the GitFlow-based branching strategy, version numbering policy, and CI/CD automation for the JUDO Platform.

## Branches

The versioning policy is based on [GitFlow](https://www.atlassian.com/git/tutorials/comparing-workflows/gitflow-workflow).

| Branch Pattern | Purpose |
|----------------|---------|
| `develop` | Latest development sources of the last active version |
| `feature/JNG-NUMBER_short_summary` | New features based on `develop` |
| `(release/)X_Y_Z` | Release branches (`release/` prefix reserved for CI) |
| `bugfix/JNG-NUMBER_short_summary` | Bug fixes based on release branches; must be applied to newer versions too |
| `support/JNG-NUMBER_short_summary` | Support branches based on release branches; must be applied to newer versions too |
| `master` | Latest released sources |

### Branch Lifecycle

```mermaid
gitGraph
    commit id: "initial"
    branch develop
    checkout develop
    commit id: "dev-1"
    branch feature/JNG-1
    commit id: "feat-1a"
    commit id: "feat-1b"
    checkout develop
    merge feature/JNG-1
    commit id: "dev-2"
    branch feature/JNG-3
    commit id: "feat-3a"
    checkout develop
    branch release/1.0-beta1
    commit id: "rel-1"
    branch bugfix/JNG-4
    commit id: "fix-4a"
    checkout release/1.0-beta1
    merge bugfix/JNG-4
    checkout develop
    merge feature/JNG-3
    checkout master
    merge release/1.0-beta1 id: "v1.0-beta1"
    checkout develop
    merge release/1.0-beta1
    commit id: "dev-3"
```

## Version Numbers

Version numbers follow semantic versioning with these rules:

| Branch Type | Version Rule |
|-------------|-------------|
| `feature/*` | **Do not change** version numbers |
| `develop` | 2nd number increases when a release branch starts |
| `bugfix/*` | **Do not change** version numbers (applied on release branches during testing before release) |
| `support/*` | 3rd number increases when started; merged back to release branch when update is released (without merging to master) |
| `hotfix/*` | 4th number increases when started (applied on both release and master branches) |

## GitHub Action Flows

The CI/CD pipeline consists of several interconnected GitHub Actions workflows.

### Build Workflow (`build.yml`)

This is the main workflow that triggers on pushes to `develop` or pull requests targeting `develop`, `master`, `increment/*`, or `release/*` branches.

```mermaid
flowchart TD
    TRIGGER["Push on develop\nor PR on develop / master / increment / release"]
    TRIGGER --> CHECK{Base branch?}

    CHECK -->|"master, release/*"| VER_RELEASE["Set version from pom.xml\n(without -SNAPSHOT)"]
    CHECK -->|"develop, increment/*"| VER_DEV["Set version:\nmajor.minor.qualifier.date_commitId_branchName"]

    VER_RELEASE --> BUILD["Build and deploy to Nexus"]
    VER_DEV --> BUILD

    BUILD --> TAG["Create git tag v{version}"]

    TAG --> CHECK2{Base branch?}

    CHECK2 -->|"increment/*, release/*"| MERGE_TAG["Create tag merge-pr/{version}"]
    MERGE_TAG --> TRIGGER_MERGE["Trigger merge-pr-tagged.yml"]

    CHECK2 -->|develop| CHANGELOG["Build change log"]
    CHANGELOG --> RELEASE["Create GitHub pre-release\nwith change log"]
```

### Merge PR Tagged Workflow (`merge-pr-tagged.yml`)

Handles automatic merging of pull requests when a `merge-pr/*` tag is pushed.

```mermaid
flowchart TD
    TRIGGER["Push on merge-pr/* tag"]
    TRIGGER --> GET_VER["Get version from tag name"]
    GET_VER --> CHECK{Version format?}

    CHECK -->|"major.minor.qualifier"| MERGE_MASTER["Merge PR to master"]
    MERGE_MASTER --> TRIGGER_RELEASE["Trigger create-release-on-master.yml"]

    CHECK -->|other| SQUASH_DEV["Squash PR to develop"]
    SQUASH_DEV --> TRIGGER_BUILD["Trigger build.yml"]

    TRIGGER_RELEASE --> CLEANUP["Delete merge-pr/{version} tag"]
    TRIGGER_BUILD --> CLEANUP
```

### Create Release on Master (`create-release-on-master.yml`)

Triggers on pushes to `master` and creates a final GitHub release.

```mermaid
flowchart LR
    TRIGGER["Push on master"] --> VERSION["Get version from tag"]
    VERSION --> LOG["Build change log"]
    LOG --> RELEASE["Create GitHub release\n(latest) with change log"]
```

### Release Workflow (`release.yml`)

Manually triggered to create release and version-bump pull requests.

```mermaid
flowchart TD
    TRIGGER["Manual trigger\nwith given version"]
    TRIGGER --> CHECK{Given version?}

    CHECK -->|"'auto'"| AUTO["Set release version\nfrom pom.xml (without -SNAPSHOT)"]
    CHECK -->|"specific"| SPECIFIC["Set release version\nto given version"]

    AUTO --> NEXT["Set next version =\nrelease qualifier + 1"]
    SPECIFIC --> NEXT

    NEXT --> PR_MASTER["Create PR on master\nwith release version"]
    NEXT --> PR_DEVELOP["Create PR on develop\nwith next version"]

    PR_MASTER --> BUILD1["Trigger build.yml"]
    PR_DEVELOP --> BUILD2["Trigger build.yml"]
```

### Full CI/CD Pipeline Overview

```mermaid
graph TB
    subgraph "Trigger Events"
        PUSH_DEV["Push to develop"]
        PR["Pull Request"]
        MANUAL["Manual Release"]
        PUSH_MASTER["Push to master"]
    end

    subgraph "Workflows"
        BUILD["build.yml"]
        MERGE_PR["merge-pr-tagged.yml"]
        CREATE_REL["create-release-on-master.yml"]
        RELEASE["release.yml"]
    end

    subgraph "Outputs"
        NEXUS["Nexus Artifacts"]
        GH_PRE["GitHub Pre-release"]
        GH_REL["GitHub Release"]
        GIT_TAG["Git Tags"]
    end

    PUSH_DEV --> BUILD
    PR --> BUILD
    BUILD --> NEXUS
    BUILD --> GIT_TAG
    BUILD -->|"develop"| GH_PRE
    BUILD -->|"release/*"| MERGE_PR

    MERGE_PR -->|"to master"| CREATE_REL
    MERGE_PR -->|"to develop"| BUILD

    PUSH_MASTER --> CREATE_REL
    CREATE_REL --> GH_REL

    MANUAL --> RELEASE
    RELEASE --> BUILD
```

## How to Develop

Issue tracking uses [JIRA](https://blackbelt.atlassian.net/jira/dashboards).

> **Important:** There is no commit without a ticket number. Every pull request and commit must include `JNG-xxx` in the message.
