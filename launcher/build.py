"""Build the Android launcher with standard Android SDK tools."""
from pathlib import Path
import os, shutil, subprocess, tempfile

def run(tool, *args):
    folder = os.environ.get("BUILD_TOOLS")
    program = shutil.which(tool, path=folder)
    if not program:
        raise SystemExit(f"Missing {tool}: set BUILD_TOOLS to the SDK build-tools version directory")
    subprocess.run([program, *args], check=True)

jar = Path(os.environ["ANDROID_JAR"]).resolve(strict=True)
with tempfile.TemporaryDirectory() as work:
    tmp = Path(work)
    drawable = tmp/"res"/"drawable-nodpi"
    drawable.mkdir(parents=True)
    shutil.copy("icon.jpg",drawable)
    run("aapt2","compile","--dir",tmp/"res","-o",tmp/"res.zip")
    run("aapt2","link","-I",jar,"--manifest","AndroidManifest.xml","-o","shell.apk",tmp/"res.zip")
    subprocess.run(["javac","--release","8","-encoding","UTF-8","-classpath",jar,"-d",tmp,"ImportActivity.java","Pack.java","DriverStore.java","GameActivity.java","SettingsActivity.java","RowFile.java"],check=True)
    Path("dex").mkdir(exist_ok=True)
    run("d8","--min-api","29","--lib",jar,"--output","dex",*sorted(tmp.rglob("*.class")))
