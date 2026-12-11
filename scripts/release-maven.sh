#!/usr/bin/env bash
#
# Licensed to the Technische Universität Darmstadt under one
#  or more contributor license agreements.  See the NOTICE file
# distributed with this work for additional information
# regarding copyright ownership.  The Technische Universität Darmstadt
# licenses this file to you under the Apache License, Version 2.0 (the
# "License"); you may not use this file except in compliance
# with the License.
#
# http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

# Tags a release and builds it into target/checkout.
#
# The poms carry no release version: they refer to ${revision}, which defaults to
# the development version (e.g. 43.0-SNAPSHOT), and a release is the same commit
# built with -Drevision=43.0. So, unlike release:prepare, this makes no version
# commits - which could not be pushed to the protected branches anyway:
#
#   1. check that the version matches the development version (43.0 or
#      43.0-beta-1 from 43.0-SNAPSHOT),
#   2. tag HEAD as inception-<version> and push the tag,
#   3. clone the tag into target/checkout and append -Drevision=<version> and
#      -Dproject.build.outputTimestamp=<commit date> to its .mvn/maven.config,
#      so that every build there - this one and the later macos and docker
#      steps - builds the release version, reproducibly,
#   4. build and install it there, signing with your GnuPG key (.asc).
#
# Nothing is deployed: the artifacts are staged on Maven Central by the
# release-maven.yml workflow, which holds the credentials and the project
# signing key, and published with release-maven-staging.yml.
#
# Re-runnable: a tag that already points at HEAD is reused, and the checkout is
# recreated each time.
#
# Usage: release-maven.sh [version] [--dry-run]

set -euo pipefail

# shellcheck source=release-functions.shlib
source "$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)/release-functions.shlib"

usage() { info "Usage: release-maven.sh [version] [--dry-run]"; }

version=""
dry_run=0
while [ $# -gt 0 ]; do
  case "$1" in
    -h|--help|help) usage; exit 0 ;;
    --dry-run) dry_run=1 ;;
    -*) die "Unknown option '$1'." ;;
    *) [ -z "$version" ] || die "Unexpected argument '$1'."; version="$1" ;;
  esac
  shift
done

revision="$(pom_revision "$PROJECT_ROOT/pom.xml")"
[ -n "$revision" ] || die "No <revision> found in $PROJECT_ROOT/pom.xml."

# Without a version, ask - `release.sh all` passes none. The suggestion is the
# final release of the development version; type e.g. 43.0-beta-1 for a beta.
if [ -z "$version" ]; then
  suggestion="${revision%-SNAPSHOT}"
  if [ "$dry_run" -eq 1 ] || [ ! -t 0 ]; then
    version="$suggestion"
  else
    read -r -p "Release version [$suggestion]: " version
    version="${version:-$suggestion}"
  fi
fi

check_release_version "$version" "$revision"
tag="$(tag_for "$version")"
checkout="$PROJECT_ROOT/target/checkout"
MVN_ARGS=(-DskipTests -Pdkpro-release clean install)

info "Releasing ${C_BOLD}$version${C_RESET} from $revision as tag $tag"
info ""
info "  git tag -a $tag && git push origin $tag"
info "  git clone --branch $tag . target/checkout"
info "  cd target/checkout && mvn ${MVN_ARGS[*]}"
info "    (with -Drevision=$version and the commit date in .mvn/maven.config)"
info ""

if [ "$dry_run" -eq 1 ]; then
  info "${C_DIM}dry run - nothing executed${C_RESET}"
  exit 0
fi

require_tool git
require_tool mvn
cd "$PROJECT_ROOT"

# The tag has to name the commit that was reviewed and merged, so the tree must
# be clean and HEAD must be on the remote. Untracked files are not built into
# the release (it is built from a clone), so they do not matter.
[ -z "$(git status --porcelain --untracked-files=no)" ] \
  || die "The working tree has uncommitted changes."
git fetch --quiet origin
[ -n "$(git branch --remotes --contains HEAD)" ] \
  || die "HEAD is not on origin. Release only commits that are merged."

head="$(git rev-parse HEAD)"
remote_tag="$(git ls-remote origin "refs/tags/$tag^{}" | awk '{print $1}')"
if [ -n "$remote_tag" ]; then
  [ "$remote_tag" = "$head" ] || die "\
Tag $tag already exists on origin at a different commit ($remote_tag)."
  info "${C_DIM}Tag $tag already on origin at HEAD - reusing it.${C_RESET}"
  git fetch --quiet origin "refs/tags/$tag:refs/tags/$tag"
else
  if git rev-parse -q --verify "refs/tags/$tag" >/dev/null; then
    [ "$(git rev-parse "$tag^{commit}")" = "$head" ] || die "\
Local tag $tag points at a different commit. Delete it first: git tag -d $tag"
  else
    git tag -a "$tag" -m "Release $version"
  fi
  git push origin "refs/tags/$tag"
fi

# The commit date pins project.build.outputTimestamp: the archive entry times,
# the build time shown in the application and the copyright year in NOTICE.txt
# all come from it, so rebuilding the tag gives the same artifacts.
timestamp="$(git log -1 --format=%cI "$tag^{commit}")"

rm -rf "$checkout"
git clone --quiet --branch "$tag" "$PROJECT_ROOT" "$checkout"
maven_config="$checkout/.mvn/maven.config"
mkdir -p "$checkout/.mvn"
{
  # One option per line: do not glue the first one to an unterminated last line
  if [ -s "$maven_config" ] && [ -n "$(tail -c1 "$maven_config")" ]; then echo; fi
  printf '%s\n' "-Drevision=$version" "-Dproject.build.outputTimestamp=$timestamp"
} >> "$maven_config"

cd "$checkout"
mvn "${MVN_ARGS[@]}"

info ""
info "Stage the Maven artifacts on Maven Central from the release tag, then publish them:"
info "  gh workflow run release-maven.yml -f tag=$tag"
info "  gh workflow run release-maven-staging.yml -f action=publish -f deployment-id=<id>"
info "Now check: release.sh status $version"
