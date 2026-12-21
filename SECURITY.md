# Security Policy

## Supported versions

Security fixes are made against the latest StudyLock release. Older versions may not receive fixes; update to the latest release when one is available.

## Reporting a vulnerability

Please report suspected security vulnerabilities privately. On GitHub, open the repository’s **Security** tab and choose **Report a vulnerability** to create a private security advisory. Do not open a public issue or pull request with details that could help someone exploit the problem.

Include the affected StudyLock version, Android version and device if relevant, steps to reproduce, and the impact you observed. Please avoid sharing real personal data, account credentials, or information from another person’s device.

The maintainers will acknowledge a report as soon as practical, investigate it, and coordinate a fix and public disclosure with the reporter. Please allow time for investigation and a release before publishing technical details.

## Security notes

- StudyLock stores app limits, usage-related state, and quiz progress locally on the device. It has no StudyLock account or application server. The updater contacts the public GitHub Releases API and downloads release APKs from GitHub.
- Usage Access and the accessibility service are sensitive Android permissions. StudyLock uses them to measure selected app use and enforce the limits the user configures. Users can review or revoke them in Android Settings.
- Installing an update requires Android’s install-source permission for StudyLock and user confirmation in the Android package installer. StudyLock does not silently install APKs.
- APKs built by this repository’s workflow use the repository’s committed development signing key so they can update development installs. This key is public and is not a production signing key. These APKs are for development and beta distribution; do not treat the debug key as a secret or use it to sign a production release.
- Release APKs should be obtained from the project’s GitHub Releases page. Check that an update comes from the expected StudyLock repository before installing it.

## Scope

This policy covers the StudyLock Android application and its repository-controlled release and update workflow. It does not cover Android, GitHub, third-party apps selected for limits, or device configuration outside StudyLock’s control.
