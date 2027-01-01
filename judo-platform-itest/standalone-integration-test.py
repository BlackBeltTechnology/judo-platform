#!/usr/bin/env python3
"""Runs the Postman collection of Northwind on the standalone distribution, without Karaf.

Needs the artifacts of one version of the platform (local repository or Nexus), newman, and a Keycloak at
JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL. The other JUDO_PLATFORM_ variables of the environment reach the application.
"""

import json
import shutil
import socket
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request
from argparse import ArgumentParser
from os import environ
from pathlib import Path

ITEST = Path(__file__).resolve().parent
TARGET = ITEST / "standalone" / "target"
HOME = TARGET / "judo-platform-standalone"
START_TIMEOUT = 180

# libraries of the reports that contain the same classes, on Karaf they are together too
# jaxb-impl: docx4j needs the old JAXB, its helper classes (istack, txw2) are also in the new one of the archive
ACCEPTED_CONFLICTS = "fop,fop-core,fr.opensagres.poi.xwpf.converter.pdf,jaxb-impl,jcl-over-slf4j"

# the values of postman-integration-test.py, which runs the same collection on Karaf
SETTINGS = {
    "JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL": "http://localhost:10000/auth",
    "JUDO_PLATFORM_OPTIMISTIC_LOCK_ENABLED": "false",
    "JUDO_PLATFORM_KEYCLOAK_DEFAULT_PASSWORD_POLICY": "SAME_EMAIL",
    "JUDO_PLATFORM_IDENTIFIER_SIGNER_SECRET": "c85830cff937442bf5993cb8f6279122cf619685802557db881c8a16825c92b33474697015ae9c50fd441c9d950d2f4c70b2ec01c17e218c93625a456997ce4c",
    "JUDO_PLATFORM_CXF_LOGGING_ENABLED": "true",
    "JUDO_PLATFORM_CXF_METRICS_ENABLED": "true",
    "JUDO_PLATFORM_METRICS_RETURNED": "true",
    "JUDO_PLATFORM_FILESTORE": "filesystem",
}


def assemble(version):
    shutil.rmtree(TARGET, ignore_errors=True)
    subprocess.run([str(ITEST.parent / "mvnw"), "-B", "-ntp", "-q", "process-resources", f"-Drevision={version}",
                    "-f", str(ITEST / "standalone" / "pom.xml")], check=True)
    java = Path(environ["JAVA_HOME"]) / "bin" / "java" if "JAVA_HOME" in environ else "java"
    subprocess.run([str(java), "-cp", str(HOME / "lib" / "*"), "hu.blackbelt.judo.platform.standalone.ApplicationAssembly",
                    str(HOME), str(TARGET / "application"), ACCEPTED_CONFLICTS], check=True)


def wait_until_ready(process, port):
    url = f"http://localhost:{port}/system/health?tags=northwind"
    begin = time.monotonic()
    while time.monotonic() - begin < START_TIMEOUT:
        if process.poll() is not None:
            sys.exit(f"The application ended with exit code {process.returncode}")
        try:
            with urllib.request.urlopen(url, timeout=5):
                print(f"Ready after {time.monotonic() - begin:.0f} seconds")
                return
        except (urllib.error.URLError, OSError):
            time.sleep(1)
    sys.exit(f"The application was not ready after {START_TIMEOUT} seconds")


def run_collection(port):
    variables = json.loads((ITEST / "itests" / "UrlVariables.postman_environment.json").read_text())
    for value in variables["values"]:
        if value["key"] == "karaf_port":
            value["value"] = str(port)
    environment = TARGET / "environment.json"
    environment.write_text(json.dumps(variables))
    collections = ITEST / "itests" / "collections"
    return subprocess.run(["newman", "run", str(collections / "Northwind.postman_collection.json"), "--working-dir", str(collections),
                           "-e", str(environment), "--timeout", "120000"]).returncode


def main():
    arguments = ArgumentParser(description=__doc__)
    arguments.add_argument("-pv", "--project-version", required=True, help="version of the platform")
    arguments.add_argument("-p", "--port", type=int, default=8181, help="port of the application")
    options = arguments.parse_args()

    # another application on this port would answer the requests of the test
    with socket.socket() as probe:
        if probe.connect_ex(("localhost", options.port)) == 0:
            sys.exit(f"Port {options.port} is already used")
    assemble(options.project_version)
    log = TARGET / "application.log"
    failed = True
    with tempfile.TemporaryDirectory() as directory, open(log, "w") as output:
        # Northwind writes a report to the working directory
        settings = {**SETTINGS, "JUDO_PLATFORM_FILESTORE_DIRECTORY": directory, **environ, "JUDO_PLATFORM_HTTP_PORT": str(options.port)}
        application = subprocess.Popen([str(HOME / "bin" / "judo")], cwd=directory, env=settings, stdout=output, stderr=subprocess.STDOUT)
        try:
            wait_until_ready(application, options.port)
            failed = run_collection(options.port) != 0
        finally:
            application.terminate()
            try:
                exit_code = application.wait(60)
            except subprocess.TimeoutExpired:
                application.kill()
                exit_code = "none, it did not stop after SIGTERM"
            # 143: ended by SIGTERM
            failed = failed or exit_code != 143
            print(f"Exit code of the application: {exit_code}")
            if failed:
                output.flush()
                print("Last lines of the log:", *log.read_text(errors="replace").splitlines()[-200:], sep="\n")
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
