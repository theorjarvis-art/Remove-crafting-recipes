"""Build the six server mods using JDK 25 and the official unobfuscated server."""
from pathlib import Path
import hashlib, os, shutil, subprocess, urllib.request, zipfile

ROOT = Path(__file__).resolve().parent
BUILD = ROOT / "build"
VERSION = "1.0.0"
SERVERS = {
    "26.3": "33680f5f2ac32864d6d7cf5e56a705fdb3e05f4c",
    "26.4": "61082a6d523bb729ae1e775a0c3c74bdee576c27",
    "26.4.1": "20079a472e74225dc17f924ae69eb7710b372f58",
}


def fetch(name, url, digest=None):
    path = BUILD / name
    path.parent.mkdir(parents=True, exist_ok=True)
    if not path.exists():
        temp = path.with_suffix(".part")
        urllib.request.urlretrieve(url, temp)
        temp.replace(path)
    if digest and hashlib.sha1(path.read_bytes()).hexdigest() != digest:
        raise ValueError(f"Checksum mismatch: {path}")
    return path


def build(mc, digest):
    server = fetch(f"{mc}/server.jar", f"https://piston-data.mojang.com/v1/objects/{digest}/server.jar", digest)
    cp = [fetch("mixin.jar", "https://maven.fabricmc.net/net/fabricmc/sponge-mixin/0.17.5+mixin.0.8.7/sponge-mixin-0.17.5+mixin.0.8.7.jar")]
    with zipfile.ZipFile(server) as bundle:
        for name in bundle.namelist():
            if name.endswith(".jar"):
                cp.append(bundle.extract(name, server.parent))
    for loader in ("fabric", "neoforge"):
        out = server.parent / loader
        if out.exists():
            shutil.rmtree(out)
        out.mkdir(exist_ok=True)
        sources = [*ROOT.glob("src/common/*.java"), ROOT / "src" / ("legacy" if mc == "26.3" else "current") / "CommandsMixin.java"]
        if loader == "neoforge":
            cp.append(fetch("dist.jar", "https://maven.neoforged.net/releases/net/neoforged/mergetool/2.0.7/mergetool-2.0.7-api.jar"))
            cp.append(fetch("loader.jar", "https://maven.neoforged.net/releases/net/neoforged/fancymodloader/loader/13.0.5/loader-13.0.5.jar"))
            sources.append(ROOT / "src/neo/NeoMod.java")
        subprocess.run(["javac", "--release", "25", "-proc:none", "-classpath",
                        os.pathsep.join(map(str, cp)), "-d", out, *sources], check=True)
        jar = BUILD / "libs" / f"remove-crafting-recipes-{loader}-{mc}-{VERSION}.jar"
        jar.parent.mkdir(exist_ok=True)
        with zipfile.ZipFile(jar, "w", zipfile.ZIP_DEFLATED) as z:
            for file in out.rglob("*.class"):
                z.write(file, file.relative_to(out))
            z.write(ROOT / "src/rcr.mixins.json", "rcr.mixins.json")
            meta = "fabric.mod.json" if loader == "fabric" else "META-INF/neoforge.mods.toml"
            z.writestr(meta, (ROOT / "src" / meta).read_text().replace("@mc@", mc).replace("@version@", VERSION))
        print(jar)


if __name__ == "__main__":
    for mc, digest in SERVERS.items():
        build(mc, digest)
