# Contributing

The code conventions, module map and build commands in [CLAUDE.md](CLAUDE.md) apply to humans and
AI agents alike. This guide defines what every pull request must contain.

## Pull Requests

- Fill in the [pull request template](.github/pull_request_template.md): what changes and why,
  and the issue it solves (`Closes #<n>`, or `Refs #<n>` for partial work).
- `./gradlew test` passes.
- The PR carries device verification evidence, or states why it needs none.

## Device Verification

Every change that can affect what the installed app does must be verified on a device, and the
PR must show the evidence as images or videos. A sentence such as "tested, works" is not
evidence. Name the device and Android version in the PR.

### What Counts As Evidence

- **UI and behavior changes**: screenshots or a screen recording of the changed screens or flow.
  For fixes, add the "before" state when it helps to compare.
- **Performance work**: before and after artifacts from the same device and the same scripted
  steps, e.g. recordings with the on-device rendering profile bars, or screenshots of the
  `dumpsys gfxinfo` output or of a Perfetto trace. A table of numbers may summarize them but
  never replaces them.
- **Dependency, SDK and manifest changes**: a smoke check of app start and the affected flows.

### Exempt Changes

Changes that can't alter what the installed app does need no evidence, but the PR says why, e.g.
"Not device-verifiable: docs only", and drops the **Evidence** heading:

- documentation and AI tooling (`CLAUDE.md`, `.claude/`);
- CI workflows and build configuration that doesn't change the app;
- tests.

### Drafts And Missing Devices

A draft PR may go without evidence while the work is in progress; its Verification line reads
"Pending device verification (draft)." Replace that line and add the evidence before marking the
PR ready for review. Without a device, the PR stays a draft until the evidence exists. The check
can't be waived in the PR, by humans or AI agents.

### Privacy

This repository is public, and uploaded files stay reachable through their URLs even after they
are removed from the PR. Check every screenshot and the whole of every recording before uploading:

- no notifications, account names, email addresses, phone numbers or other personal data;
- no API keys, tokens, passwords, `local.properties` content or other secrets;
- no other apps or unrelated content. Re-capture or crop instead of blurring.

Prefer an emulator or a test device, and turn on Do Not Disturb while capturing. The System UI
demo mode only cleans up the status bar; it doesn't silence notifications.

### Attaching Evidence

Drag and drop the files into the **Evidence** section of the PR description on GitHub. GitHub
rejects large files, so keep videos short and compressed.
