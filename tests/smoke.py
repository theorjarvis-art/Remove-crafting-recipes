"""Run after build.py. Supply a scratch directory containing <mc>/fabric.jar
and <mc>/neo/run.sh (installed server launchers). Never point at a live server.
"""
import concurrent.futures, json, os, subprocess, sys, zipfile
from pathlib import Path

root = Path(__file__).resolve().parents[1]
build = root / "build"
base = Path(sys.argv[1]).resolve()


def run(jar):
    loader, mc, _ = jar.stem.rsplit("-", 3)[1:]
    work = base / mc
    command = ["java", "-jar", "fabric.jar"]
    if loader == "neoforge":
        work /= "neo"
        command = ["sh", "run.sh"]
    if not (work / command[-1]).is_file():
        raise FileNotFoundError(work)
    if loader == "neoforge":
        args = next(work.glob("libraries/net/neoforged/neoforge/*/unix_args.txt")).read_text().splitlines()
        index = args.index("-classpath") + 1
        launcher = build / "launcher" / mc
        subprocess.run(["javac", "-proc:none", "-cp", args[index], "-d", launcher,
                        root / "tests/NeoSmoke.java"], cwd=work, check=True)
        args[index] += ":" + str(launcher)
        args[index + 1] = "NeoSmoke"
        (launcher / "args.txt").write_text("\n".join(args))
        command = ["java", "@" + str(launcher / "args.txt")]
    config = work / "config/remove-crafting-recipes.txt"
    config.parent.mkdir(exist_ok=True)
    mod = work / "mods" / jar.name
    mod.parent.mkdir(exist_ok=True)
    if config.exists() or mod.exists():
        raise RuntimeError(f"Use an empty test installation: {work}")
    cp = [build / "mixin.jar", *(build / mc / "META-INF").rglob("*.jar")]
    output = build / "tests" / loader / mc
    subprocess.run(["javac", "-proc:none", "-cp", os.pathsep.join(map(str, cp)), "-d", output,
                    root / "tests/SmokeMixin.java"], check=True)
    try:
        config.write_text("minecraft:netherite_sword_smithing\n")
        with zipfile.ZipFile(jar) as original, zipfile.ZipFile(mod, "x") as test:
            for name in original.namelist():
                data = original.read(name)
                if name == "rcr.mixins.json":
                    spec = json.loads(data)
                    spec["mixins"].append("SmokeMixin")
                    data = json.dumps(spec)
                test.writestr(name, data)
            for file in output.rglob("*.class"):
                test.write(file, file.relative_to(output))
        log = work / "smoke.log"
        with log.open("w") as f:
            status = subprocess.call(command + ["--initSettings"], cwd=work, stdout=f, stderr=subprocess.STDOUT)
        passed = not status and "RCR smoke passed" in log.read_text()
        print(loader, mc, "PASS" if passed else f"FAIL: {log}", flush=True)
        return passed
    finally:
        config.unlink(missing_ok=True)
        mod.unlink(missing_ok=True)


with concurrent.futures.ThreadPoolExecutor(2) as pool:
    sys.exit(0 if all(list(pool.map(run, sorted((build / "libs").glob("*.jar"))))) else 1)
