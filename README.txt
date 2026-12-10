BUILD THE APK WITHOUT ANDROID STUDIO
1. Create a free account at github.com and make a new repository (any name).
2. Click "uploading an existing file" and drag in EVERYTHING inside this folder
   (including the hidden .github folder), then commit.
   Tip: if the .github folder won't upload by drag-and-drop, use Add file > Create new file,
   name it .github/workflows/build.yml and paste the contents of that file.
3. Open the Actions tab, wait ~5-8 minutes for "Build APK" to turn green.
4. Open the finished run, download "StudyPlanner-APK" (zip) from Artifacts, unzip it.
5. Copy app-debug.apk to your phone, tap it, allow "install unknown apps", install.
