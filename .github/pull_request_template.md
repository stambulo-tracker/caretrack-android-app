## Summary

Briefly describe what this PR changes.

Example:
- connect CareTrack tracker list to `GET /trackers`
- add network DTOs and repository
- add ViewModel/UI state for loading, content, empty and error states
- render real tracker data in the existing `DevicesScreen`

## Scope

This PR includes:
- ...

This PR does NOT include:
- ...

Example:
- no Tracker details screen
- no map integration
- no tracker commands
- no observation session logic

## Backend / API

API used:
- `GET /trackers`

Contract changes:
- [ ] No backend changes
- [ ] Backend changes included
- [ ] API contract changed

Notes:
- ...

## UI / UX

Describe visible UI changes.

Example:
- existing tracker cards now display real backend data
- existing empty state is preserved
- network errors show an error state

Screenshots:
<!-- Add screenshots if UI changed -->

## Implementation

Main technical changes:
- ...
- ...
- ...

Architecture notes:
- ...

## Verification

Local checks:

- [ ] `testDebugUnitTest`
- [ ] `lintDebug`
- [ ] `assembleDebug`
- [ ] App launched on emulator/device
- [ ] Main scenario manually verified

Manual verification steps:
1. ...
2. ...
3. ...

## CI

- [ ] GitHub Actions passed
- [ ] No new warnings/errors introduced

## Known limitations

- None

or:

- ...
- ...

## Checklist

- [ ] Changes are limited to the intended CareTrack task
- [ ] Existing `design-tokens` and `ui-lib` conventions are preserved
- [ ] No unnecessary dependencies/frameworks added
- [ ] No secrets or local configuration committed
- [ ] Code is reasonably testable
- [ ] No unrelated refactoring included
