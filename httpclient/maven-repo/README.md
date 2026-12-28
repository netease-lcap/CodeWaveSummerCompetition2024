# CI local Maven repository

This directory is used only when Maven is running in CI (`env.CI=true`), through the `ci-local-maven-repo` profile in `pom.xml`.

The repository CI installs only `nasl-metadata-maven-plugin` 1.3.0/1.4.0/1.4.1, and the GitHub-hosted runner cannot access the NetEase internal Maven repository (403). The artifacts below are the minimal set needed by `httpclient`:

- `com.netease.lowcode:nasl-metadata-maven-plugin:1.4.3`
- `com.netease.lowcode:lcap-annotation:1.0.4`
- `com.netease.cloud:codewave-file-connector-library:1.0.3`

Normal local builds can continue to use the internal Maven settings; no credentials are stored here.
