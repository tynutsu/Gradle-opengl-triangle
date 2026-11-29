#!/bin/sh
# Genereaza imaginile de referinta (golden images) pentru testul GL.
# Ruleaza testul RenderContentTest cu -DupdateGolden=true, pentru toate
# cele 3 marimi fixe: 16:9 (512x288), 4:3 (512x384), patrat (256x256).
# Imaginile ajung in src/test/resources/renderEngine/:
#   golden-triangle-16x9.png, golden-triangle-4x3.png, golden-triangle-1x1.png
# Verifica-le cu ochii, apoi da-le commit - abia dupa aia testul GL compara in CI.
# Folosire (din radacina proiectului):
#   ./scripts/generate-golden-images.sh
set -e
cd "$(dirname "$0")/.."

RUN="gradle test --tests *RenderContentTest* -DupdateGolden=true"
if [ -x ./gradlew ]; then
  RUN="./gradlew test --tests *RenderContentTest* -DupdateGolden=true"
fi

if command -v xvfb-run >/dev/null 2>&1; then
  xvfb-run -a $RUN
else
  $RUN
fi

echo ""
echo "Gata. Imagini generate in src/test/resources/renderEngine/:"
ls -lh src/test/resources/renderEngine/golden-triangle-*.png
echo "Verifica-le, apoi: git add src/test/resources/renderEngine/golden-triangle-*.png ; git commit -m 'Add golden images for GL test' ; git push"
