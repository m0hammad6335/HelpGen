"""Run HelpGen on a throwaway Spigot server JAR (including legacy 1.8.x builds)."""

import argparse
from pathlib import Path
import queue
import re
import shutil
import subprocess
import tempfile
import threading
import time


def wait_for(output, process, predicate, timeout):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        try:
            line = output.get(timeout=1)
        except queue.Empty:
            if process.poll() is not None:
                raise RuntimeError(f"Spigot exited early with code {process.returncode}")
            continue
        if predicate(re.sub(r"\x1b\[[0-9;]*m", "", line)):
            return
    raise TimeoutError("Expected Spigot response did not arrive")


def run(args):
    server = args.server.resolve()
    eula = args.eula.resolve()
    plugin = args.plugin.resolve()
    if "eula=true" not in eula.read_text(encoding="utf-8").splitlines():
        raise ValueError("Provide an eula.txt where the operator accepted the Minecraft EULA")

    with tempfile.TemporaryDirectory(prefix="helpgen-spigot-smoke-") as directory:
        work = Path(directory)
        shutil.copy(server, work / "spigot.jar")
        shutil.copy(eula, work / "eula.txt")
        (work / "plugins").mkdir()
        shutil.copy(plugin, work / "plugins" / plugin.name)
        (work / "server.properties").write_text(
            "server-ip=127.0.0.1\nserver-port=0\nonline-mode=false\n"
            "level-name=smoke-world\nlevel-type=FLAT\ngenerate-structures=false\n"
            "allow-nether=false\nview-distance=3\n",
            encoding="ascii",
        )
        process = subprocess.Popen(
            [args.java, "-Xms256M", "-Xmx1200M", "-jar", "spigot.jar", "nogui"],
            cwd=work,
            stdin=subprocess.PIPE,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            encoding="utf-8",
            errors="replace",
            bufsize=1,
        )
        output = queue.Queue()
        transcript = []

        def read_console():
            for line in process.stdout:
                transcript.append(line)
                output.put(line)
                print(line.rstrip(), flush=True)

        reader = threading.Thread(target=read_console, daemon=True)
        reader.start()
        try:
            wait_for(output, process, lambda line: "Done (" in line, args.timeout)
            for command, expected in (
                ("version HelpGen", "HelpGen version "),
                ("helpgen config get empty-help", "empty-help = list"),
                ("helpgen config reload", "HelpGen saved"),
            ):
                process.stdin.write(command + "\n")
                process.stdin.flush()
                wait_for(output, process, lambda line: expected in line, 30)
            process.stdin.write("stop\n")
            process.stdin.flush()
            if process.wait(timeout=60) != 0:
                raise RuntimeError("Spigot did not exit cleanly")
            reader.join(5)
            if not any("Enabling HelpGen " in line for line in transcript):
                raise RuntimeError("HelpGen enable event missing from server log")
            if any("Error occurred while enabling HelpGen" in line for line in transcript):
                raise RuntimeError("HelpGen startup failed")
        finally:
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=10)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait()
            process.stdin.close()
            reader.join(3)
            process.stdout.close()
    print("HelpGen Spigot startup, console commands and shutdown passed.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--server", required=True, type=Path, help="Spigot server JAR")
    parser.add_argument("--eula", required=True, type=Path, help="Accepted eula.txt")
    parser.add_argument("--plugin", required=True, type=Path, help="HelpGen plugin JAR")
    parser.add_argument("--java", default="java", help="Java executable")
    parser.add_argument("--timeout", type=int, default=240)
    run(parser.parse_args())
