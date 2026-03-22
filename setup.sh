#!/bin/bash
echo "============================================"
echo "  Custom Crafting Table - Mod Setup"
echo "============================================"
echo ""

# Create the .github/workflows directory
mkdir -p .github/workflows
echo "Created .github/workflows/ directory"

# Write the workflow file
cat > .github/workflows/main.yml << 'WORKFLOW'
name: Build Mod
on:
  push:
    branches: [ "**" ]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v3
        with:
          gradle-version: '8.1.1'
      - name: Build with Gradle
        run: gradle build
      - name: Upload JAR
        uses: actions/upload-artifact@v4
        with:
          name: customcrafting-mod
          path: build/libs/*.jar
WORKFLOW

echo "Workflow file created at: .github/workflows/main.yml"
echo ""

# Verify essential files exist
MISSING=0
if [ ! -f "build.gradle" ]; then
    echo "[ERROR] build.gradle not found! Make sure you unzipped into your repo root."
    MISSING=1
fi
if [ ! -d "src/main/java" ]; then
    echo "[ERROR] src/main/java not found! Make sure you unzipped into your repo root."
    MISSING=1
fi
if [ ! -f "settings.gradle" ]; then
    echo "[ERROR] settings.gradle not found!"
    MISSING=1
fi

if [ $MISSING -eq 0 ]; then
    echo "============================================"
    echo "  ALL GOOD! Your project is ready."
    echo ""
    echo "  Next steps:"
    echo "    1. git add -A"
    echo "    2. git commit -m 'Initial mod setup'"
    echo "    3. git push"
    echo ""
    echo "  The Actions tab will show the build running."
    echo "============================================"
else
    echo ""
    echo "[ERROR] Some files are missing. Did you unzip"
    echo "        into the correct directory?"
fi
