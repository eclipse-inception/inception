---
name: "📦 Feature release (for developers)"
about: Release checklist for feature releases (first digit increase)
---

**GitHub issue tracker**
- [ ] Ensure all issues and PRs are resolved/merged

**Release**
- [ ] Run the *Release* workflow on the branch to release (version: first digit increased)
- [ ] Bump the development version of the released branch in a pull request
- [ ] Review and edit the draft release notes
- [ ] Run the *Publish a release* workflow with the command from the release run's summary
- [ ] Check with `scripts/release-status.sh <version>`
- [ ] Close the milestone

**Github pages**
- [ ] Update the `releases.yml` file
- [ ] Add release documentation to GitHub pages (the `docs` artifact of the release run)

**Demo server**
- [ ] Update the demo instance to the release version

**Mailing list**
- [ ] Send release announcement to mailing list

**[Eclipse project management (PMI)](https://projects.eclipse.org/projects/technology.inception)**
- [ ] Check that the date of this release's record in the PMI is still correct
- [ ] Create the record of the next feature release in the PMI (*Create a new release* on the project page), with its planned date and a short plan, and announce the plan on the mailing list
