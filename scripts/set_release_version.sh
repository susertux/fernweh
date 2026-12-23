#!/usr/bin/env bash
# Setzt die Versions-Literale in app/build.gradle.kts vor dem Taggen eines Releases.
#
# Aufruf: scripts/set_release_version.sh vX.Y[.Z][-unstable.N]
#
# versionCode-Schema identisch zur CI (.github/workflows/release.yml):
#   vc = (Anzahl aller v*-Tags INKL. des neuen Tags) + 1
# Vor dem Tag existieren bereits <count> v*-Tags, der neue wird Nr. <count+1>,
# die CI zählt nach dem Push also <count+1> Tags => vc = count + 2.
#
# Danach committen und den Tag auf DIESEN Commit setzen — dann stimmen die Literale
# (Fallback für lokale Builds und den F-Droid-Buildserver) exakt mit der CI-Version überein
# und F-Droid kann sie per UpdateCheckData-Regex aus app/build.gradle.kts lesen.
set -euo pipefail

tag="${1:?Usage: $0 vX.Y[-unstable.N]}"
[[ "$tag" =~ ^v[0-9]+\.[0-9]+(\.[0-9]+)?(-unstable\.[0-9]+)?$ ]] || { echo "Tag '$tag' ist kein gueltiges vX.Y[.Z][-unstable.N]" >&2; exit 1; }

name="${tag#v}"
count=$(git tag --list 'v*' | wc -l)
vc=$((count + 2))

sed -i -E "s/^(val releaseVersionCodeFallback = )[0-9]+.*/\1$vc/" app/build.gradle.kts
sed -i -E "s/^(val releaseVersionNameFallback = )\"[^\"]*\"/\1\"$name\"/" app/build.gradle.kts

echo "Tag:     $tag"
echo "Name:    $name"
echo "v*-Tags: $count (vor dem Tag) -> versionCode $vc (CI: count+1 Tags nach dem Push, +1)"
echo "app/build.gradle.kts aktualisiert — jetzt committen und den Tag auf diesen Commit setzen:"
echo "  git add app/build.gradle.kts && git commit -m \"chore: Versions-Literale auf $tag (vc $vc)\""
echo "  git tag $tag && git push origin main $tag"
