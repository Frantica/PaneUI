#!/usr/bin/env bash
# Checks that PaneUI is ready to release, without uploading anything.
#
#   1. Set VERSION_NAME in gradle.properties to the release, such as 0.1.1.
#   2. Date its entry in CHANGELOG.md: "## 0.1.1 (2027-01-15)".
#   3. Run this from the repo root:  ./scripts/release-check.sh
#
# It never prints a secret: for the credentials it only says whether each one is set.
# When everything passes it prints the upload steps.

set -u
cd "$(dirname "$0")/.."

passed=0
failed=0
pass() { printf '  \033[32mPASS\033[0m %s\n' "$1"; passed=$((passed + 1)); }
fail() { printf '  \033[31mFAIL\033[0m %s\n' "$1"; failed=$((failed + 1)); }
step() { printf '\n\033[1m%s\033[0m\n' "$1"; }

# Gradle needs JDK 21 or newer; use Android Studio's own when none is set.
if [ -z "${JAVA_HOME:-}" ]; then
    for jbr in "/c/Program Files/Android/Android Studio Quail2/jbr" "/Applications/Android Studio.app/Contents/jbr/Contents/Home"; do
        [ -d "$jbr" ] && export JAVA_HOME="$jbr" && break
    done
fi

version=$(grep '^VERSION_NAME=' gradle.properties | cut -d= -f2 | tr -d '\r')
group=$(grep '^GROUP=' gradle.properties | cut -d= -f2 | tr -d '\r')
modules="paneui paneui-tokens paneui-motion paneui-glass"
printf 'Release check for %s:%s\n' "$group" "$version"

step "Version"
case "$version" in
    *-SNAPSHOT|"") fail "VERSION_NAME is '$version'; set it to the release, such as 0.1.1" ;;
    *) pass "VERSION_NAME is $version" ;;
esac
if git rev-parse -q --verify "refs/tags/v$version" >/dev/null; then
    fail "tag v$version already exists; this version is released"
else
    pass "tag v$version is free"
fi
if grep -q "^## $version ([0-9]\{4\}-[0-9]\{2\}-[0-9]\{2\})" CHANGELOG.md; then
    pass "CHANGELOG.md has a dated entry for $version"
else
    fail "CHANGELOG.md needs a line '## $version (YYYY-MM-DD)'"
fi
if grep -q "$group:paneui:$version" README.md; then
    pass "README.md installs $version"
else
    fail "README.md install line should say $group:paneui:$version"
fi

step "Git"
branch=$(git rev-parse --abbrev-ref HEAD)
[ "$branch" = main ] && pass "on main" || fail "on '$branch', not main"
if [ -z "$(git status --porcelain --untracked-files=no)" ]; then
    pass "no uncommitted changes"
else
    fail "uncommitted changes; commit them so the release matches a commit:"
    git status --short --untracked-files=no | sed 's/^/         /'
fi
if git fetch -q origin main 2>/dev/null; then
    if [ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ]; then
        pass "main matches GitHub"
    else
        fail "main differs from GitHub; push or pull first"
    fi
else
    fail "could not reach GitHub to compare main"
fi

step "Secrets (names only, never values)"
props="$HOME/.gradle/gradle.properties"
for name in mavenCentralUsername mavenCentralPassword signingInMemoryKey signingInMemoryKeyPassword; do
    if [ -f "$props" ] && grep -q "^$name=." "$props"; then
        pass "$name is set in ~/.gradle/gradle.properties"
    else
        fail "$name is missing from ~/.gradle/gradle.properties"
    fi
done
if grep -qiE "^(mavenCentral|signing)" gradle.properties; then
    fail "the project's gradle.properties holds a credential; move it to ~/.gradle/gradle.properties"
else
    pass "no credentials in the project's gradle.properties"
fi

step "Build, tests, API and lint (a few minutes)"
if ./gradlew -q checkKotlinAbi testAndroidHostTest :catalog:shared:compileKotlinIosArm64 :catalog:android:assembleDebug lint >build/release-check.log 2>&1; then
    pass "API unchanged or accepted, tests, iOS compile, demo build and lint"
else
    fail "the build failed; the end of build/release-check.log:"
    tail -20 build/release-check.log | sed 's/^/         /'
fi

step "Trial publish into a scratch folder"
scratch=$(mktemp -d)
repo="$scratch"
command -v cygpath >/dev/null && repo=$(cygpath -m "$scratch")
if ./gradlew -q publishToMavenLocal "-Dmaven.repo.local=$repo" >build/release-publish.log 2>&1; then
    base="$scratch/$(echo "$group" | tr . /)"
    poms=$(find "$base" -name "*-$version.pom" | wc -l | tr -d ' ')
    [ "$poms" = 16 ] && pass "16 artifacts: 4 modules, each with Android and two iOS parts" || fail "$poms artifacts, expected 16"
    if find "$base" -maxdepth 1 -name 'catalog*' | grep -q .; then fail "the demo was published"; else pass "the demo is not published"; fi
    for m in $modules; do
        pom="$base/$m/$version/$m-$version.pom"
        missing=""
        for tag in name description url license developer scm; do grep -q "<$tag>" "$pom" 2>/dev/null || missing="$missing $tag"; done
        [ -z "$missing" ] && pass "$m POM has what Central requires" || fail "$m POM lacks:$missing"
        [ -f "$base/$m/$version/$m-$version-sources.jar" ] && pass "$m has sources" || fail "$m has no sources jar"
    done
    files=$(find "$base" -type f \( -name "*.pom" -o -name "*.jar" -o -name "*.aar" -o -name "*.klib" -o -name "*.module" \) | wc -l | tr -d ' ')
    signed=$(find "$base" -type f -name "*.asc" | wc -l | tr -d ' ')
    [ "$signed" -ge "$files" ] && [ "$files" -gt 0 ] && pass "all $files files are signed" || fail "$signed of $files files are signed; check the key and its passphrase"
else
    fail "the trial publish failed; the end of build/release-publish.log:"
    tail -20 build/release-publish.log | sed 's/^/         /'
fi
rm -rf "$scratch"

printf '\n%d passed, %d failed\n' "$passed" "$failed"
if [ "$failed" -gt 0 ]; then
    printf 'Fix the failures above, then run this again.\n'
    exit 1
fi
cat <<EOF

Ready to release $version:
  1. ./gradlew publishToMavenCentral
  2. On https://central.sonatype.com, Deployments: when it says Validated, press Publish.
  3. Tag it:  git tag -a v$version -m "PaneUI $version" && git push origin v$version
  4. Set VERSION_NAME to the next -SNAPSHOT and commit.
EOF
