#!/usr/bin/env bash
#
# Copyright (c) Contributors to the Eclipse Foundation
#
# See the NOTICE file(s) distributed with this work for additional
# information regarding copyright ownership.
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
# http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#
# SPDX-License-Identifier: Apache-2.0

# Renders the notes for a GitHub release from release-notes.md.template, with
# GitHub's generated changelog since the previous release, and prints them.
#
# The release workflow uses them for the draft it creates. Run it locally to
# preview the notes, or to re-render them for a draft whose notes were lost.
#
# The changelog is post-processed to match past releases: the pull requests of
# one issue are merged into a single entry listing all of their links, each
# entry gets the emoji of its issue type, and the entries are sorted by type and
# issue number. What the issues do not record is left to editing the draft: the
# sections of a feature release, the experimental marker and entries whose type
# does not fit how they should be presented.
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

# The emoji an issue gets in the notes, from its type, or from its labels for
# documentation. The emojis differ from those in the type names on purpose; they
# are the ones past release notes use. Empty for an issue without a type, or one
# that cannot be read.
issue_emoji() {
  local fields type labels
  fields="$(gh api "repos/$REPO/issues/$1" \
    --jq '[.type.name // "", ([.labels[].name] | join(","))] | @tsv' 2>/dev/null)" \
    || { printf 'Could not read issue #%s - no emoji for it.\n' "$1" >&2; return 0; }
  IFS=$'\t' read -r type labels <<<"$fields" || true
  case ",$labels," in
    *",📖 Documentation,"*) printf '📘\n'; return 0 ;;
  esac
  case "$type" in
    *Enhancement) printf '⭐️\n' ;;
    *Bug) printf '🦟\n' ;;
    *Removal) printf '🪦\n' ;;
    *Refactoring) printf '⚙️\n' ;;
  esac
}

# Rewrites the "What's Changed" list of GitHub's generated changelog:
#
#   * #6174 - Upgrade dependencies by @a in .../pull/6175
#   * #6174 - Upgrade dependencies by @a in .../pull/6196
#
# becomes
#
#   * ⚙️ #6174 - Upgrade dependencies by @a in .../pull/6175, .../pull/6196
#
# Both title styles are recognised, "#<n> - " and "Issue #<n>: ". Entries
# without an issue number (such as from bots) keep their line and follow the
# others. Everything outside the list is passed through unchanged.
decorate_changelog() {
  local changes="$1" emojis issue
  emojis="$(mktemp)"
  for issue in $(sed -nE 's/^\* (Issue )?#([0-9]+)(:| -) .*/\2/p' "$changes" | sort -un); do
    printf '%s\t%s\n' "$issue" "$(issue_emoji "$issue")" >>"$emojis"
  done

  awk -F '\t' -v emojis="$emojis" '
    BEGIN {
      while ((getline line < emojis) > 0) {
        split(line, f, "\t")
        emoji[f[1]] = f[2]
      }
      rank["⭐️"] = 1; rank["📘"] = 2; rank["🦟"] = 3; rank["🪦"] = 4; rank["⚙️"] = 5
    }

    function flush(    i, j, t, n, e, prefix) {
      # Insertion sort by type, then issue number; the lists are short.
      for (i = 2; i <= count; i++) {
        t = order[i]
        for (j = i - 1; j >= 1 && key[order[j]] > key[t]; j--) order[j + 1] = order[j]
        order[j + 1] = t
      }
      for (i = 1; i <= count; i++) {
        n = order[i]
        e = emoji[n]
        prefix = (e == "") ? "" : e " "
        print "* " prefix title[n] " by " authors[n] " in " urls[n]
      }
      for (i = 1; i <= others; i++) print other[i]
      count = 0; others = 0
      split("", order); split("", title); split("", authors); split("", urls)
      split("", key); split("", other)
    }

    /^## / || /^\*\*Full Changelog\*\*/ {
      if (inlist) flush()
      inlist = ($0 == "## What'"'"'s Changed")
      print
      next
    }

    inlist && /^\* / {
      # "* <title> by @<author> in <url>"
      nf = split($0, w, " ")
      if (nf >= 5 && w[nf - 1] == "in" && w[nf - 3] == "by" && w[nf - 2] ~ /^@/) {
        url = w[nf]; author = w[nf - 2]
        t = substr($0, 3, length($0) - 2 - length(" by " author " in " url))
        if (t ~ /^(Issue #[0-9]+: |#[0-9]+ - )/) {
          match(t, /#[0-9]+/)
          n = substr(t, RSTART + 1, RLENGTH - 1) + 0
          if (!(n in title)) {
            order[++count] = n
            title[n] = t
            authors[n] = author
            urls[n] = url
            r = (emoji[n] in rank) ? rank[emoji[n]] : 6
            key[n] = r * 10000000 + n
          }
          else {
            urls[n] = urls[n] ", " url
            if (index(", " authors[n] ", ", ", " author ", ") == 0)
              authors[n] = authors[n] ", " author
          }
          next
        }
      }
      other[++others] = $0
      next
    }

    # A blank line inside the list is kept, but the entries collected so far
    # are written out first so that the line stays after them.
    inlist && /^$/ { flush(); print; next }

    { print }

    END { if (inlist) flush() }
  ' "$changes"
  local status=$?
  rm -f "$emojis"
  return $status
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

# The notes are better undecorated than missing: if the post-processing fails,
# the plain changelog stays.
decorated_file="$(mktemp)"
trap 'rm -f "$changes_file" "$decorated_file"' EXIT
if decorate_changelog "$changes_file" >"$decorated_file"; then
  cp "$decorated_file" "$changes_file"
else
  printf 'Could not decorate the changelog - using it as generated.\n' >&2
fi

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
