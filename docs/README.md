# Effort Logs Documentation

Welcome to the documentation for **Effort Logs** (`RyuuXdd/EffortLogs`), an independent Android personal productivity, habit-building, wellness, and effort-journaling product built with Kotlin and Jetpack Compose.

## Documentation Governance: Historical vs. Current vs. Future

To avoid confusion between original academic deliverables, actual shipped code, and planned improvements, all documentation in this repository follows three explicit boundaries:

1. **Current Implementation (Source of Truth):** All active Markdown documents under `docs/` describe the **actual verified codebase** in `app/src/main/` and `app/src/test/`. Where the implementation diverges from earlier plans, the actual code is treated as the baseline and any known discrepancies are labeled explicitly.
2. **Future Plans:** Unimplemented backlog items, partial-feature completions, bugfixes, and product enhancements are isolated in [Development Roadmap](development-roadmap.md) and tagged as `Partial` or `Planned` in [Product Backlog](product-backlog.md).
3. **Historical Records:** Original university group-project artifacts (CS 403, Duy Tan University, originally hosted under `vanduy311005/EffortLog-Android`) are preserved unmodified in [`docs/archive/original-team-documents/`](archive/original-team-documents/) for historical traceability only. They must not be used as current technical specifications.

## Document Index

| Document | Audience & Purpose | Status |
|---|---|---|
| [Product Overview](product-overview.md) | Vision, standalone product transition, core pillars, privacy & hybrid AI model | Current |
| [Product Requirements](product-requirements.md) | Functional & non-functional specifications, voice STT priority, bilingual NLP, AI opt-in rules | Current |
| [Product Backlog](product-backlog.md) | Prioritized PBIs (`PBI-01`–`PBI-18`), post-MVP product capabilities, and implementation status | Current + Planned |
| [Development Roadmap](development-roadmap.md) | Phased plan for bugfixes, deferred backlog completion, and standalone product evolution | Future |
| [System Architecture](system-architecture.md) | Pragmatic MVVM, `AppContainer` manual DI, package layout, Hybrid AI HTTP/SSE client, audio/STT lifecycle | Current |
| [Database Documentation](database-design.md) | Room DB `effort_log.db` v3 schema, migrations, ERD, and complete `SharedPreferences` data dictionary | Current |
| [Feature Documentation](feature-documentation.md) | Detailed behavior of every shipped screen, sheet, widget, and domain engine | Current |
| [Development Guide](development-guide.md) | Local toolchain setup, building, adding features, LocalChat AI server configuration | Current |
| [Testing Strategy](testing-strategy.md) | JUnit 4 unit test suite (22 files / 96 tests), instrumented test status, manual & coverage gaps | Current |
| [Deployment Guide](deployment-guide.md) | Release build preparation, network/key hardening, backup rules, and distribution checklist | Current |

## Root Repository Files

- [`README.md`](../README.md) — Public repository landing page and quick-start build instructions.
- [`AGENTS.md`](../AGENTS.md) — Dedicated instructions and guardrails for AI coding agents (kept separate from product/technical documentation).

## Historical Archive Inventory

The [`docs/archive/original-team-documents/`](archive/original-team-documents/) directory preserves all 14 original group-project files untouched:

- Management & Planning: `DA_Proposal-ver.1.0.docx`, `DA_ProjectPlan-ver.1.1.docx`, `DA_ProjectConfigurationManagement-ver.1.1.docx`, `DA_MeetingReport-ver_1_3.docx`
- Requirements & Backlog: `DA_ProductBacklog-ver_1_2.docx`, `DA_SprintBacklog-ver_1_2.xlsx`, `DA_UserStory-ver.1.1.docx`
- Design: `DA_ProductArchitecture-ver.1.2.docx`, `DA_DatabaseDesign-ver.1.1.docx`, `DA_UserInterfaceDesign-ver.1.1.docx`
- QA & Test: `DA_TestPlan-ver.1.1.docx`, `DA_TestCaseSprint1-ver.1.1.xlsx`, `DA_TestCaseSprint2-ver.1.1.xlsx`, `DA_TestReport-ver.1.1.xlsx`
