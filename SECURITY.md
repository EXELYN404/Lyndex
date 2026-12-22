# Security Policy

## Supported versions

Lyndex is pre-1.0. Security fixes land on the default branch and the latest
tagged release. Older tags are not maintained.

## Reporting a vulnerability

Do not open a public issue for a suspected vulnerability. Use GitHub's private
vulnerability reporting for `EXELYN404/Lyndex`, or contact a maintainer directly.

Include:

- A description of the issue and the affected component.
- Steps to reproduce, with the smallest reliable case.
- The expected and observed behaviour.
- The commit, tag or build in which you observed it.
- Any relevant logs with tokens, cookies and personal data removed.

## Response

Maintainers aim to acknowledge a report within three business days and to agree
on a disclosure timeline with the reporter. Please allow time for a fix and a
coordinated release before publishing details.

## Signing material

Release keystores, `keystore.properties`, API keys and `.env` files must never be
committed. The repository ignores them. If a secret is exposed, rotate it and
notify the maintainers immediately.
