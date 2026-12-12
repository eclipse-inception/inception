---
name: "📦 Bug-fix release (for developers)"
about: Release checklist for bug-fix releases (second-digit increase)
---

**GitHub issue tracker**
- [ ] Ensure all issues and PRs are resolved/merged

**Release**
- [ ] Run the *Release* workflow on the branch to release (version: second digit increased)
- [ ] Bump the development version of the released branch in a pull request
- [ ] Review and edit the draft release notes
- [ ] Run the *Publish a release* workflow with the command from the release run's summary
- [ ] Check with `scripts/release-status.sh <version>`
- [ ] Close the milestone

**Github pages**
- [ ] Update the `releases.yml` file
- [ ] Add release documentation to GitHub pages (the `docs` artifact of the release run)

**Demo/test server**
- [ ] *stable instance*: Update to release version
- [ ] *community instance*: Update to release version
- [ ] *demo instance*: Update to release version

**Mailing list**
- [ ] Send release announcement to mailing list
