# Custom Crafting Table Mod

**Forge 1.20.1** | **JDK 17** | **Gradle 8.1.1**

A block that lets you save custom crafting recipes that work in ALL crafting stations.

---

## Setup — 3 Steps

### 1. Unzip into your repo folder
Extract all files into the root of your GitHub repo folder.

### 2. Run the setup script
This creates the GitHub Actions workflow (hidden `.github` folder that unzip tools often skip):

- **Windows:** Double-click `SETUP.bat`
- **Mac/Linux:** Run `bash setup.sh`

The script will tell you if everything is in the right place.

### 3. Push to GitHub
```
git add -A
git commit -m "Initial mod setup"
git push
```

Go to your repo → **Actions** tab → you'll see "Build Mod" running. When it finishes, download the JAR from the build artifacts.

---

## How to Use In-Game

1. Craft the Custom Crafting Table: 8 Purple Dye around a Crafting Table
2. Place and right-click it to open the GUI
3. Put ingredients in the 3×3 grid and your desired output in the output slot
4. Click "Save Recipe"
5. The recipe now works in ALL crafting tables (vanilla, player inventory, modded)

## Commands
| Command | Permission | Description |
|---------|-----------|-------------|
| `/customcrafting list` | Anyone | Shows all saved recipes |
| `/customcrafting count` | Anyone | Shows recipe count |
| `/customcrafting remove <index>` | Op | Removes a recipe by index |
| `/customcrafting clear` | Op | Removes all recipes |
