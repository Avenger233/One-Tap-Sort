"""Checks the release jars contain their loader metadata and entry points."""
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parent
ARTIFACTS = {
    "fabric": ("fabric/build/libs/sortkey-fabric-1.21.1-1.0.0.jar", "fabric.mod.json", "com/example/sortkey/fabric/SortKeyClient.class"),
    "forge": ("forge/build/libs/sortkey-forge-1.21.1-1.0.0.jar", "META-INF/mods.toml", "com/example/sortkey/forge/ClientEvents.class"),
    "neoforge": ("neoforge/build/libs/sortkey-neoforge-1.21.1-1.0.0.jar", "META-INF/neoforge.mods.toml", "com/example/sortkey/neoforge/ClientEvents.class"),
}
for loader, (relative_path, metadata_path, entry_class) in ARTIFACTS.items():
    jar_path = ROOT / relative_path
    if not jar_path.is_file():
        raise SystemExit(f"Missing {loader} jar: {jar_path}")
    with ZipFile(jar_path) as jar:
        names = set(jar.namelist())
        missing = {metadata_path, entry_class, "com/example/sortkey/common/SortPlanner.class"} - names
        if missing:
            raise SystemExit(f"{loader} jar missing entries: {sorted(missing)}")
        metadata = jar.read(metadata_path).decode("utf-8")
        if "1.21.1" not in metadata or "SortKey" not in metadata and "sortkey" not in metadata:
            raise SystemExit(f"Unexpected {loader} metadata: {metadata_path}")
    print(f"OK {loader}: {relative_path}")
