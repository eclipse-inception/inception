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

# Renders the notes for a GitHub release from release-notes.md.template, with
# GitHub's generated changelog since the previous release, and prints them.
#
# The release workflow uses them for the draft it creates. Run it locally to
# preview the notes, or to re-render them for a draft whose notes were lost.
# The issue-type emojis past releases carry are not reproduced - GitHub's
# generated changelog has no way to know them - so add those while editing the
# draft if wanted.
#
# Needs the release tags locally (git fetch --tags) and a gh login, or GH_TOKEN.
#
# Usage: release-notes.sh <version>

set -euo pipefail

# shellcheck source=release-functions.shlib
source "$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)/release-functions.shlib"

case "${1:-}" in
  ''|-h|--help|help) info "Usage: release-notes.sh <version>"; exit 0 ;;
esac
version="$1"
tag="$(tag_for "$version")"

# The release this one upgrades from, and what the changelog is diffed against.
#
# 'inception-[0-9]*' rather than 'inception-*': the latter also matches the old
# inception-app-* tags, which sort above everything and would produce a changelog
# spanning years.
#
# Betas are skipped for a final release: 41.0's notes say "from 40.6 to 41.0",
# not from 41.0-beta-2, even though the beta sorts higher. For a beta itself the
# preceding beta is the right comparison, so they are kept in that case.
# Picks the greatest tag strictly below this version rather than simply the
# newest one, so rendering the notes of an older release still compares against
# the right predecessor instead of the latest tag in the repository.
previous_tag() {
  local tags
  tags="$(git -C "$PROJECT_ROOT" tag --list 'inception-[0-9]*' --sort=-v:refname \
    | grep -vFx "$tag")"
  if is_beta_version "$version"; then
    # sort -V treats 41.0 as *lower* than 41.0-beta-1, so the final release of
    # the same base would be picked as a beta's predecessor. Drop it.
    tags="$(grep -vFx "$(tag_for "$(base_version_for "$version")")" <<<"$tags" || true)"
  else
    tags="$(grep -v -- '-beta' <<<"$tags" || true)"
  fi
  # sort -V puts our tag among the others; whatever lands just after it is the
  # next lower version.
  printf '%s\n%s\n' "$tags" "$tag" | sort -Vr | grep -A1 -Fx "$tag" | tail -1
}

# A .0 release carries features; anything else is bugfixes only.
release_kind() {
  case "$version" in
    *-beta*) printf 'This is a beta release.\n' ;;
    *.0) printf 'This is a feature and bug fix release.\n' ;;
    *) printf 'This is a bug fix release.\n' ;;
  esac
}

java_release() {
  sed -n 's|.*<maven.compiler.release>\([0-9]*\)</maven.compiler.release>.*|\1|p' \
    "$PROJECT_ROOT/inception/pom.xml" | head -1
}

# GitHub generates the same "## What's Changed" + "Full Changelog" block that
# past releases carry, so it is fetched rather than rebuilt from the git log.
# The tag has to exist on GitHub for this.
changelog() {
  gh api "repos/$REPO/releases/generate-notes" \
    -f tag_name="$tag" -f previous_tag_name="$prev" --jq '.body' 2>/dev/null \
    || info "(changelog generation failed - fill this in manually)"
}

require_tool gh
git -C "$PROJECT_ROOT" rev-parse -q --verify "refs/tags/$tag" >/dev/null 2>&1 \
  || die "Tag $tag does not exist locally (git fetch --tags)."

prev="$(previous_tag)"
[ "$prev" != "$tag" ] || die "No release before $tag found among the local tags."
prev_version="${prev#inception-}"
java_ver="$(java_release)"
[ -n "$java_ver" ] || die "Could not read maven.compiler.release from inception/pom.xml."

TEMPLATE="$SCRIPT_DIR/release-notes.md.template"
[ -f "$TEMPLATE" ] || die "Template not found: $TEMPLATE"

# Placeholders rather than a sourced heredoc: the template is prose that gets
# edited as text, and a heredoc would evaluate any $ or backtick it happens to
# contain. The changelog is many lines, and BSD awk rejects newlines in -v
# values, so it is passed as a file and spliced in line by line.
changes_file="$(mktemp)"
trap 'rm -f "$changes_file"' EXIT
changelog >"$changes_file"

awk -v kind="$(release_kind)" -v changes_file="$changes_file" \
    -v version="$version" -v prev="$prev_version" -v java="$java_ver" \
    -v fingerprint="$(signing_key_fingerprint_grouped)" '
  {
    gsub(/\{\{RELEASE_KIND\}\}/, kind)
    gsub(/\{\{PREVIOUS_VERSION\}\}/, prev)
    gsub(/\{\{JAVA_VERSION\}\}/, java)
    gsub(/\{\{SIGNING_KEY_FINGERPRINT\}\}/, fingerprint)
    gsub(/\{\{VERSION\}\}/, version)
    if ($0 == "{{CHANGELOG}}") {
      while ((getline line < changes_file) > 0) print line
      next
    }
    print
  }
' "$TEMPLATE"
