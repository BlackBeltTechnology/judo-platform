#!/usr/bin/env python3

import os
import signal
import shlex
import socket
import time
from argparse import ArgumentParser
from http.client import HTTPResponse
from math import floor
from os import makedirs, environ, listdir
from os.path import join, normpath, dirname, realpath
from re import compile, sub
from shutil import rmtree, copytree, copy, get_terminal_size
from subprocess import PIPE, Popen, TimeoutExpired, getoutput
from time import sleep
from urllib.request import urlopen

environ["JUDO_STARTUP_FEATURE"] = "judo-platform-default"  # judo-platform-example-northwind-esm for northwind test
environ["JUDO_PLATFORM_MODEL_PIPELINE"] = "all-in-bundle"
environ["JUDO_PLATFORM_OPTIMISTIC_LOCK_ENABLED"] = "false"
environ["JUDO_PLATFORM_KEYCLOAK_DEFAULT_PASSWORD_POLICY"] = "SAME_EMAIL"
environ["JUDO_PLATFORM_IDENTIFIER_SIGNER_SECRET"] = "c85830cff937442bf5993cb8f6279122cf619685802557db881c8a16825c92b33474697015ae9c50fd441c9d950d2f4c70b2ec01c17e218c93625a456997ce4c"
environ["JUDO_PLATFORM_CXF_LOGGING_ENABLED"] = "true"
environ["JUDO_PLATFORM_CXF_METRICS_ENABLED"] = "true"
environ["JUDO_PLATFORM_METRICS_RETURNED"] = "true"
environ["JUDO_PLATFORM_FILESTORE"] = "filesystem"
environ["KARAF_DEBUG"] = "true"
if "JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL" not in os.environ:
    environ["JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL"] = "http://localhost:10000/auth"
environ["EXTRA_JAVA_OPTS"] = "-Xms1024m -Xmx1024m"
environ["JUDO_PLATFORM_APPLICATION_BANNER_FONTS"] = "Rounded.flf"
environ["JUDO_PLATFORM_APPLICATION_BANNER_HSL_START"] = "0,1,0.5"
environ["JUDO_PLATFORM_APPLICATION_BANNER_HSL_END"] = "1,1,0.5"


file_directory = dirname(realpath(__file__))
models_directory = join(file_directory, "models")
itest_directory = join(file_directory, "itests")
target_directory = join(file_directory, "target")
karaf_directory = join(file_directory, ".karaf")
deploy_directory = join(karaf_directory, "deploy")
karaf_log_directory = join(karaf_directory, "data", "log")
itest_report_directory = join(itest_directory, "reports")
itest_collection_directory = join(itest_directory, "collections")

red_color = "\u001b[31m"
green_color = "\u001b[32m"
reset_color = "\u001b[0m"

tick_mark = f"{green_color}\u2713{reset_color}"
cross_mark = f"{red_color}\u292C{reset_color}"
animation_index = 0
animation_symbols = [
    "|    |",
    "|=   |",
    "|==  |",
    "|=== |",
    "| ===|",
    "|  ==|",
    "|   =|",
    "|    |",
    "|    |",
    "|   =|",
    "|  ==|",
    "| ===|",
    "|=== |",
    "|==  |",
    "|=   |",
    "|    |",
]


def loading(loading_message: str):
    global animation_index
    print(f"{animation_symbols[animation_index]} {loading_message}\r", end="", flush=True)
    animation_index = (animation_index + 1) % len(animation_symbols)


def clean_line():
    try:
        is_ci = ci
    except NameError:
        is_ci = False
    if not is_ci:
        line = ""
        for _ in range(get_terminal_size((100, 100)).columns):
            line += " "
        print(f"\r{line}\r", end="", flush=True)


disabled_itests = []  # Do not delete this. Disabled itests should be listed here.


def wait_for_process(command_str: str, timeout_sec: float, suppress_output: bool = False) -> int:
    wire = PIPE if suppress_output else None
    process = Popen(shlex.split(command_str), stdout=wire, stderr=wire)
    try:
        process.communicate(timeout=timeout_sec)
        return process.returncode
    except KeyboardInterrupt:
        print(f"\n{command_str}: process interrupted", flush=True)
        process.kill()
        return -1
    except TimeoutExpired:
        print(f"\n{command_str}: process timed out", flush=True)
        process.kill()
        return -1


def get_version_of(executable: str) -> bool:
    print(f"Get version of {executable}...\r", end="", flush=True)
    try:
        version_check_process = Popen(shlex.split(f"{executable} --version"), stdout=PIPE, stderr=PIPE)
    except:
        clean_line()
        print(f"{cross_mark}{red_color} {executable} is not installed{reset_color}", flush=True)
        return False

    try:
        stdout, _ = version_check_process.communicate(timeout=5)
        if version_check_process.returncode:
            clean_line()
            print(f"{cross_mark}{red_color} Get version of {executable}{reset_color}", flush=True)
            if stdout:
                print(f"{red_color}{stdout}{reset_color}", flush=True)
            return False
        else:
            clean_line()
            print(f"{tick_mark} Get version of {executable}: {stdout.decode('utf-8')}", flush=True)
    except KeyboardInterrupt:
        print(f"\n{executable}: process ({version_check_process.pid}) interrupted", flush=True)
        version_check_process.kill()
        exit(-1)
    except TimeoutExpired:
        clean_line()
        print(f"{cross_mark}{red_color} Process ({version_check_process.pid}) to get version of {executable} timed out{reset_color}\n", flush=True)
        version_check_process.kill()
        exit(-1)
    return True


arg = ArgumentParser(description="Postman Integration Test Runner")

arg.add_argument("-v", "--version", action="store_true", help="Check version of required executables.")
arg.add_argument("-p", "--port", metavar="PORT", action="store", dest="karaf_port", default=8181,
                 help="Set port used for karaf. Default is 8181")
model_group = arg.add_mutually_exclusive_group()
model_group.add_argument("-m", "--model", metavar="LIST", action="store",
                         help="Specify models. List of comma (,) separated model names. "
                              "When test is ignored, pattern can be used as well. E.g.: CRUD*.")
model_group.add_argument("-n", "--northwind", action="store_true",
                         help="ESM Northwind model will be used instead of built ESM models.")
arg.add_argument("-B", "--no-build", action="store_true", dest="no_build",
                 help="Ignore building models. Use already in models directory (if exists).")
arg.add_argument("-D", "--no-deploy", action="store_true", dest="no_deploy",
                 help="Ignore deploying models. Use already in deploy directory (if exists).")
arg.add_argument("-k", "--keep-karaf", action="store_true", dest="keep_karaf", help="Ignore unpacking karaf.")
arg.add_argument("-ak", "--artifact-karaf", action="store_true", dest="artifact_karaf", help="Unpacking karaf from artifact.")
test_group = arg.add_mutually_exclusive_group()
test_group.add_argument("-T", "--ignore-test", action="store_true", dest="ignore_test",
                        help="Ignore running postman tests. Start karaf in foreground with full log.")
test_group.add_argument("-f", "--force-disabled", action="store_true", dest="force_disabled",
                        help="Ignore if tests are disabled.")
arg.add_argument("-K", "--without-karaf", action="store_true", dest="without_karaf", help="Ignore starting karaf.")
arg.add_argument("-ti", "--test-iterations", metavar="ITERATIONS", action="store", dest="test_iterations", default=1,
                 help="Set the number of iterations of each postman test. Default is 1.")
arg.add_argument("-tt", "--test-threads", metavar="THREADS", action="store", dest="test_threads", default=1,
                 help="Set the number of threads on which each postman test ran. Default is 1.")
arg.add_argument("-t", "--threads", metavar="THREADS", action="store", dest="threads", default=4,
                 help="Set the number of threads on test compile run. Default is 4.")
arg.add_argument("-d", "--dialect", metavar="DIALECT", action="store", dest="dialect", default="hsqldb",
                 help="Set database dialect used for karaf. Default is hsqldb. Available dialects: postgresql, hsqldb")
arg.add_argument("-pp", "--postgres-port", metavar="POSTGRES_PORT", action="store", dest="postgres_port", default=5432,
                 help="Set port used for postgresql. Default is 5432")
arg.add_argument("-pv", "--project-version", metavar="PROJECT_VERSION", action="store", dest="project_version",
                 help="Project version retrieve the artifacts (on CI the target version). When it's not defined the project's version is used.")

arg_list = arg.parse_args()
karaf_port = int(arg_list.karaf_port)
postgres_port = int(arg_list.postgres_port)
project_version = arg_list.project_version

print("\nPostman Integration Test\n", flush=True)


def get_maven():
    return normpath(join(file_directory, "..", "mvnw"))


if arg_list.version:
    all_ok = True
    all_ok = get_version_of("java") and all_ok
    all_ok = get_version_of(get_maven()) and all_ok
    all_ok = get_version_of("newman") and all_ok
    if not all_ok:
        exit(-1)
    exit(0)

try:
    _ = environ["CI"]
    ci = True
    environ["KARAF_DEBUG"] = "false"
except:
    ci = False

def extract_karaf():
    print("Unpack karaf and copy to itest project...\r", end="", flush=True)

    rmtree(karaf_directory, ignore_errors=True)
    try:
        makedirs(karaf_directory)
    except Exception as e:
        clean_line()
        print(f"{cross_mark}{red_color} Unable to create .karaf directory", flush=True)
        print(f"{e}{reset_color}", flush=True)
        exit(-1)

    karaf_target = normpath(join(file_directory, "..", "judo-platform-sdk-karaf-offline", "target"))
    karaf_tar_gz = None
    karaf_tar_gz_regexp = compile("judo-platform-sdk-karaf-offline-.*?\\.tar\\.gz$")
    karaf_target_list = listdir(karaf_target)
    for _file in karaf_target_list:
        if karaf_tar_gz_regexp.match(_file):
            karaf_tar_gz = join(karaf_target, _file)
            break

    if karaf_tar_gz is None:
        clean_line()
        print(f"{cross_mark}{red_color} Karaf package cannot be found{reset_color}", flush=True)
        exit(-1)

    unpack = f"tar xzf {karaf_tar_gz} -C {karaf_directory} --strip-components=1"
    if wait_for_process(unpack, 60, suppress_output=True):
        clean_line()
        print(f"{cross_mark}{red_color} Unable unpack karaf and copy to itest project{reset_color}", flush=True)
        exit(-1)

    clean_line()
    print(f"{tick_mark} Unpack karaf and copy to itest project", flush=True)

    assembly_etc = normpath(join(file_directory, "..", "judo-platform-sdk-karaf-offline", "target", "assembly", "etc"))
    override_etc = normpath(join(file_directory, "..", "override", "etc"))

    print("Copy assembly/etc to .karaf/etc...\r", end="", flush=True)
    karaf_etc = join(karaf_directory, 'etc')
    rmtree(karaf_etc, ignore_errors=True)
    try:
        copytree(assembly_etc, karaf_etc)
        clean_line()
        print(f"{tick_mark} Copy assembly/etc to .karaf/assembly", flush=True)
    except Exception as e:
        clean_line()
        print(f"{cross_mark}{red_color} Unable to copy assembly/etc to .karaf directory", flush=True)
        print(f"{e}{reset_color}", flush=True)
        exit(-1)

    print("Copy override/etc to .karaf/etc...\r", end="", flush=True)
    try:
        recursive_copy(override_etc, karaf_etc)
        clean_line()
        print(f"{tick_mark} Copy override/etc to .karaf/assembly", flush=True)
    except Exception as e:
        clean_line()
        print(f"{cross_mark}{red_color} Unable to copy override/etc to .karaf directory", flush=True)
        print(f"{e}{reset_color}", flush=True)
        exit(-1)

def unpack_artifact_karaf():
    print("Unpack karaf from artifact to itest project...\r", end="", flush=True)

    rmtree(karaf_directory, ignore_errors=True)
    rmtree(join(target_directory, 'dependency-maven-plugin-markers'), ignore_errors=True)

    pom_xml = join(file_directory, 'pom.xml')

    version = project_version
    if not version:
        version = getoutput(
            get_maven() + f" org.apache.maven.plugins:maven-help-plugin:3.2.0:evaluate -Dtycho.mode=maven -DskipModules=true -Dexpression=project.version -q -DforceStdout -f {pom_xml}")

    print(f"Version: {version}")
    build = get_maven() + f" install -P unpackKarafFromArtifact -D karaf-dir={karaf_directory} -D revision={version} -f {pom_xml}"
    if wait_for_process(build,  120):
        print(f"{cross_mark}{red_color} Unable to unpack karaf from artifact", flush=True)
        print(f"{reset_color}", flush=True)
        exit(-1)

    print("Unpack karaf from artifact to itest project was successful.\r", end="", flush=True)

def recursive_copy(src, dst):
    os.chdir(src)
    for item in os.listdir():

        if os.path.isfile(item):
            copy(item, dst)

        elif os.path.isdir(item):
            new_dst = os.path.join(dst, item)
            os.mkdir(new_dst)
            recursive_copy(os.path.abspath(item), new_dst)


def search_models(model_location) -> [str]:
    try:
        target_classes_paths = listdir(model_location)
    except Exception as e:
        print(f"\n{cross_mark}{red_color} {model_location} directory does not exist or unable to read", flush=True)
        print(f"{e}{reset_color}", flush=True)
        return []

    _models = []
    for path in target_classes_paths:
        if os.path.isdir(join(model_location, path)):
            _models.append(path)

    if not _models:
        print(f"\n{cross_mark}{red_color} No models found in {model_location}{reset_color}", flush=True)
        return []

    _models.sort()
    print(f"\n{green_color} Models: {models}{reset_color}", flush=True)
    return _models


def search_jar(jar_dir_path) -> os.path:
    try:
        file_list = listdir(jar_dir_path)
    except:
        return None

    jar_file_regex = compile("judo-platform-itest-models-.*?\\.jar$")
    jar_file = None
    for _file in file_list:
        if jar_file_regex.match(_file):
            jar_file = join(jar_dir_path, _file)
            break
    return jar_file


def search_jar_with_models(jar_dir_path) -> [str]:
    jar_file = search_jar(jar_dir_path)

    if jar_file is None:
        print(f"\n{cross_mark}{red_color} No jar found in {jar_dir_path}{reset_color}", flush=True)
        exit(-1)

    jar_content = Popen(shlex.split(f"jar tf {jar_file}"), stdout=PIPE, stderr=PIPE)
    try:
        stdout, _ = jar_content.communicate(timeout=5)
        if jar_content.returncode:
            print(f"\n{cross_mark}{red_color} Unable to determine content of {jar_file}{reset_color}", flush=True)
            return []
        esm_model_regex = compile(".*?-esm\\.model$")
        _models = []
        for model_path in stdout.decode('utf-8').splitlines(keepends=False):
            if esm_model_regex.match(model_path):
                _models.append(os.path.split(model_path)[1].replace("-esm.model", ""))
        _models.sort()
        return _models
    except TimeoutExpired:
        print(f"\n{cross_mark}{red_color} Unable to determine content of {jar_file}{reset_color}", flush=True)
        return []
    except:
        return []


# def save_models():
#     print(f"Copy packed model(s) into models directory...\r", end="", flush=True)
#     jar_file = search_jar(target_directory)
#     if not jar_file:
#         clean_line()
#         print(f"{cross_mark}{red_color} Unable to locate jar file in target directory{reset_color}", flush=True)
#         exit(-1)
#
#     rmtree(models_directory, ignore_errors=True)
#     try:
#         makedirs(models_directory)
#     except Exception as e:
#         clean_line()
#         print(f"{cross_mark}{red_color} Unable to create models directory", flush=True)
#         print(f"{e}{reset_color}", flush=True)
#         exit(-1)
#     try:
#         copy(jar_file, models_directory)
#         clean_line()
#         print(f"{tick_mark} Copy packed model(s) into models directory", flush=True)
#     except Exception as e:
#         clean_line()
#         print(f"{cross_mark}{red_color} Unable to copy packed model(s) to models directory", flush=True)
#         print(f"{e}{reset_color}", flush=True)
#         exit(-1)


def build_models(model_name: str = "CRUD_*") -> [str]:
    print("Build itest models...", flush=True)

    version = project_version
    if not version:
        version = getoutput(get_maven() + f" org.apache.maven.plugins:maven-help-plugin:3.2.0:evaluate -Dtycho.mode=maven -DskipModules=true -Dexpression=project.version -q -DforceStdout")

    print(f"Version: {version}")

    pom_xml = join(file_directory, 'pom.xml')

    if model_name.endswith('*'):
        build = get_maven() + f" clean install -P generate-itest-models -D model-name={model_name} -D revision={version} -D threads=1 -f {pom_xml}"
    else:
        build = get_maven() + f" clean install -P generate-itest-models -D model-names-list=\"{model_name}\" -D revision={version} -D threads=1 -f {pom_xml}"

    if wait_for_process(build, 1200):
        exit(-1)

    model_location = join(target_directory, "classes", "models")
    pom_xml = join(model_location, 'pom.xml')
    build = get_maven() + f" clean install -T {arg_list.threads} -f {pom_xml}"
    if wait_for_process(build, 1200):
        exit(-1)


    # model_location = join(target_directory, "classes", "model")
    # _models = search_models(model_location)
    # if not _models:
    #     print(f"\n{cross_mark}{red_color} There are no models in {model_location} directory{reset_color}", flush=True)
    #     exit(-1)
    #
    # model_names = ""
    # for model_name in _models:
    #     model_names += f"name={model_name},"
    # model_names = model_names[:-1]
    #
    # pack = get_maven() + f" install -P pack-models -D model-names-list={model_names} -f {pom_xml}"
    # if wait_for_process(pack, 60):
    #     exit(-1)
    # save_models()

    #model_location = join(target_directory, "classes", "models")
    _models = search_models(model_location)

    _models.sort()
    return _models


def copy_package_to_deploy(models : [str]):
    print("Copy packed model(s) into .karaf/deploy...\r", end="", flush=True)

    # build_target = models_directory
    packed_models = None
#    packed_models_regexp = compile("judo-platform-itest-models-.*?\\.jar$")
    packed_models_regexp = compile(".*?\\.jar$")

    # build_target_list = listdir(build_target)
    # for _file in build_target_list:
    #     if packed_models_regexp.match(_file):
    #         packed_models = join(build_target, _file)
    #         break
    for model in models:
        build_target = join(file_directory, "target", "classes", "models", model, "target")
        print(f"{green_color} Search {model} model JAR artifact: {build_target} {reset_color}", flush=True)
        build_target_list = listdir(build_target)
        for _file in build_target_list:
            if packed_models_regexp.match(_file):
                if packed_models is None:
                    packed_models = []
                packed_models.append(join(build_target, _file))
                break

    if packed_models is None:
        clean_line()
        print(f"{cross_mark}{red_color} Packed models cannot be found{reset_color}", flush=True)
        exit(-1)

    print(f"{green_color} Founded: {packed_models} {reset_color}", flush=True)

    rmtree(deploy_directory, ignore_errors=True)
    try:
        makedirs(deploy_directory)
        for packed_model in packed_models:
            copy(packed_model, deploy_directory)
    except Exception as e:
        clean_line()
        print(f"{cross_mark}{red_color} Unable to copy packed model to deploy directory", flush=True)
        print(f"{e}{reset_color}", flush=True)
        exit(-1)

    clean_line()
    print(f"{tick_mark} Copy packed model(s) into .karaf/deploy", flush=True)

def copy_northwind_deploy():
    print("Copy northwind feature into .karaf/deploy...\r", end="", flush=True)

    rmtree(deploy_directory, ignore_errors=True)
    try:
        makedirs(deploy_directory)
        pom_xml = join(file_directory, 'pom.xml')
        version = project_version
        if not version:
            version = getoutput(get_maven() + f" org.apache.maven.plugins:maven-help-plugin:3.2.0:evaluate -Dtycho.mode=maven -DskipModules=true -Dexpression=project.version -q -DforceStdout -f {pom_xml}")

        # artifacts = [
        #     "hu.blackbelt.judo.platform:judo-platform-northwind-esm-model",
        #     "hu.blackbelt.judo.platform:judo-platform-northwind-esm-sdk",
        #     "hu.blackbelt.judo.platform:judo-platform-northwind-esm-rest",
        #     "hu.blackbelt.judo.platform:judo-platform-northwind-esm-internal",
        #     "hu.blackbelt.judo.platform:judo-platform-northwind-esm-app",
        #     "hu.blackbelt.judo.platform:judo-platform-northwind-esm-report"
        # ]
        #
        # for artifact in artifacts:
        #     build = get_maven() + f" org.apache.maven.plugins:maven-dependency-plugin:3.5.0:copy -Dartifact={artifact}:{version} -DoutputDirectory={deploy_directory} -f {pom_xml}"
        #     if wait_for_process(build, 1200):
        #         clean_line()
        #         print(f"{cross_mark}{red_color} Unable to copy northwind feature to deploy directory", flush=True)
        #         exit(-1)
        build = get_maven() + f" org.apache.maven.plugins:maven-dependency-plugin:3.5.0:copy -Dartifact=hu.blackbelt.judo.platform:judo-platform-sdk-karaf-features:{version}:xml:features-northwind -DoutputDirectory={deploy_directory} -f {pom_xml}"
        if wait_for_process(build, 1200):
            clean_line()
            print(f"{cross_mark}{red_color} Unable to copy northwind feature to deploy directory", flush=True)
            exit(-1)

    except Exception as e:
        clean_line()
        print(f"{cross_mark}{red_color} Unable to copy packed model to deploy directory", flush=True)
        print(f"{e}{reset_color}", flush=True)
        exit(-1)

    clean_line()
    print(f"{tick_mark} Copy northwind feature into .karaf/deploy", flush=True)


def check_port():
    print(f"Checking localhost {karaf_port}...\r", end="", flush=True)

    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        try:
            s.connect(("localhost", karaf_port))
            used = True
        except OSError:
            used = False

    clean_line()
    if used:
        print(f"{cross_mark}{red_color}Checking localhost {karaf_port}: port is already used{reset_color}", flush=True)
        exit(-1)
    else:
        print(f"{tick_mark} Checking localhost {karaf_port}: port is not used", flush=True)


def set_karaf_port():
    print("Karaf port configuration started...\r", end="", flush=True)

    try:
        config_path = join(karaf_directory, "etc", "org.ops4j.pax.web.cfg")
        with open(config_path, "r") as config_file:
            content = sub(r"(org\.osgi\.service\.http\.port\s*=\s*)\d+",
                          r"\g<1>" + str(karaf_port),
                          config_file.read())
        with open(config_path, "w") as config_file:
            config_file.write(content)
    except Exception as e:
        clean_line()
        print(f"{cross_mark}{red_color} Karaf port configuration failed", flush=True)
        print(f"{e}{reset_color}", flush=True)
        exit(-1)

    clean_line()
    print(f"{tick_mark} Karaf port configuration finished. Active port: {karaf_port}", flush=True)


def set_karaf_dialect():
    if arg_list.dialect == "postgresql":
        environ["JUDO_PLATFORM_RDBMS_DIALECT"] = "postgresql"
        environ["JUDO_PLATFORM_RDBMS_DB_HOST"] = "localhost"
        environ["JUDO_PLATFORM_RDBMS_DB_PORT"] = str(postgres_port)
        environ["JUDO_PLATFORM_RDBMS_DB_USER"] = "judo"
        environ["JUDO_PLATFORM_RDBMS_DB_PASSWORD"] = "judo"
        environ["JUDO_PLATFORM_RDBMS_DB_DATABASE"] = "judo"


def karaf_start():
    check_port()
    set_karaf_port()
    set_karaf_dialect()

    print("Starting karaf...", flush=True)

    start = f"{join(karaf_directory, 'bin', 'karaf')} run clean debug"
    if wait_for_process(start, 3600):
        exit(-1)


def karaf_stop_background():
    print("Stopping karaf...\r", end="", flush=True)

    stop = join(karaf_directory, 'bin', 'stop')
    if wait_for_process(stop, 10, suppress_output=True):
        clean_line()
        print(f"{cross_mark}{red_color} Unable to stop karaf{reset_color}", flush=True)
        exit(-1)

    used = True

    try_count = 0
    max_try = 60

    while used and try_count < max_try:
        with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
            try:
                s.connect(("localhost", karaf_port))
                used = True
            except OSError:
                used = False
        sleep(1)
        try_count += 1

    if used:
        print(f"\n Could not shutdown karaf, force stop", flush=True)
        pid = read_karaf_pid();
        if pid != -1:
            os.kill(pid, signal.SIGKILL) #or signal.SIGTERM
        else:
            print(f"\n{cross_mark}{red_color} Could not shutdown or kill karaf{reset_color}", flush=True)
            exit(-1)
    clean_line()
    print(f"{tick_mark} Stopping karaf", flush=True)

def read_karaf_pid():
    number = -1
    pidfilename = join(karaf_directory, 'karaf.pid')
    try:
        with open(pidfilename, 'r') as file:
            content = file.read().strip()
            if content:
                number = int(content)
    except (FileNotFoundError, ValueError, Exception):
        pass  # Any error results in default -1
    return number

def karaf_start_background():
    if not models:
        print(f"\n{cross_mark}{red_color} There are no models deployed{reset_color}", flush=True)
        exit(-1)

    check_port()
    set_karaf_port()
    set_karaf_dialect()

    print("Starting karaf in background initiated...\r", end="", flush=True)

    start_background = f"{join(karaf_directory, 'bin', 'start')} clean debug"
    if wait_for_process(start_background, 10, suppress_output=True):
        clean_line()
        print(f"{cross_mark}{red_color} Unable to start karaf in background{reset_color}", flush=True)
        exit(-1)

    clean_line()
    print(f"{tick_mark} Starting karaf in background initiated\n", flush=True)

    print("Deployed models:", flush=True)
    i = 0
    for model_name in models:
        i += 1
        print(f"{i}. {model_name}", flush=True)
    print(flush=True)

    done = False
    try_count = 0
    delay_multiplier = 3
    max_try = (420 if ci else 180) // delay_multiplier
    loading_time = 10 * delay_multiplier
    model_count = len(models)
    progress_bar = ""
    percentage = ""
    in_progress = list(models)

    while not done and try_count < max_try:
        try_count += 1
        try_remaining = max_try - try_count
        clean_line()
        if ci:
            print(f"starting karaf... {try_remaining}", flush=True)
        for _ in range(loading_time):
            if not ci:
                loading(f"starting karaf... {try_remaining} {progress_bar} {percentage}")
            sleep(0.1)

        clean_line()
        count = 0
        in_progress_length = len(in_progress)
        if not ci:
            loading("health check... 0%")
        for model in in_progress:
            try:
                model_response: HTTPResponse = \
                    urlopen(f"http://localhost:{karaf_port}/system/health?tags={model}", timeout=5)
                if model_response.status == 200 and model in model_response.read().decode('utf-8'):
                    in_progress.remove(model)
            except:
                pass
            count += 1
            if not ci:
                loading(f"health check... {round(count / in_progress_length * 100)}%")

        in_progress_length = len(in_progress)
        progress_bar = "["
        for _ in range(model_count - in_progress_length):
            progress_bar += "="
        for _ in range(in_progress_length):
            progress_bar += " "
        progress_bar += "]"
        percentage = f"{round((model_count - in_progress_length) / model_count * 100, 2)}%"

        done = in_progress_length == 0

    clean_line()
    if done:
        print(f"{tick_mark} karaf started {progress_bar} {percentage}\n", flush=True)
    else:
        print(f"{cross_mark}{red_color} starting karaf failed {progress_bar} {percentage}", flush=True)
        with open(join(karaf_log_directory, "failed.html"), "w") as failed_html:
            try:
                failed_html.write(
                    urlopen(f"http://localhost:{karaf_port}/system/health?tags=*", timeout=10).read())
            except Exception as e:
                print("Unable to save health check response", flush=True)
                print(f"{e}", flush=True)

        print(f"{reset_color}Model(s) couldn't be deployed in the given time.\n"
              f"Check {karaf_log_directory} directory for further information", flush=True)
        if ci:
            with open(join(karaf_log_directory, "karaf.log"), "r") as karaf_log:
                print(karaf_log.read(), flush=True)
        karaf_stop_background()
        exit(-1)


def time_format(sec: float) -> str:
    if sec < 60:
        return f"{round(sec, 3)} s"
    else:
        minute = floor(sec / 60)
        remaining_sec = round(sec - minute * 60)
        return f"{'0' if minute < 10 else ''}{minute}:{'0' if remaining_sec < 10 else ''}{remaining_sec} min"


def run_itest(index: int, collection_name: str) -> bool:
    if not arg_list.force_disabled and collection_name in disabled_itests:
        print(f"- {index}. collection disabled: {collection_name}", flush=True)
        return True

    report_files = []
    running_itests = []
    failed_threads = []
    makedirs(join(itest_report_directory, collection_name))

    start_time = time.time()
    if ci:
        print(f"{index}. collection run started: {collection_name}...", flush=True)
    else:
        print(f"{index}. collection run started: {collection_name}\r", end="", flush=True)
    for i in range(int(arg_list.test_threads)):
        report_file = open(join(itest_report_directory, collection_name, f"{collection_name}_t{i}.txt"), "w")
        report_files.append(report_file)
        running_itests.append((i, Popen(shlex.split(
            f"newman run {join(itest_collection_directory, collection_name + '.postman_collection.json')} "
            f"--working-dir {itest_collection_directory} "
            f"-e {join(itest_directory, 'UrlVariables_configured.postman_environment.json')} "
            f"-n {arg_list.test_iterations} "
            f"--timeout 120000"),
            stdout=report_file, stderr=report_file)))

    global failed_itests
    while running_itests:
        for running_itest in running_itests:
            itest_threads, itest_process = running_itest
            if itest_process.poll() is not None:
                if itest_process.returncode:
                    failed_threads.append(itest_threads)
                    failed_itests.append(
                        join(itest_report_directory, collection_name, f"{collection_name}_t{itest_threads}.txt"))
                running_itests.remove(running_itest)
        if not ci:
            loading(f"{index}. collection run started: {collection_name}...")
        sleep(0.1)
    duration_sec = time.time() - start_time
    for report_file in report_files:
        report_file.close()

    completed = not failed_threads
    clean_line()
    if completed:
        print(f"{tick_mark} {index}. collection run completed: {collection_name} {time_format(duration_sec)}", flush=True)
    else:
        print(f"{cross_mark}{red_color} {index}. collection run failed: {collection_name} {time_format(duration_sec)}{reset_color}", flush=True)
        if int(arg_list.test_threads) > 1:
            failed_threads.sort()
            print(f"    {red_color}failed threads: {failed_threads}{reset_color}", flush=True)
        with open(join(karaf_log_directory, "karaf.log"), "r") as karaf_log:
            print(karaf_log.read(), flush=True)
    return completed


def itest_runner() -> bool:
    if not models:
        print(f"\n{cross_mark}{red_color} There are no models to run tests on{reset_color}", flush=True)
        if not arg_list.without_karaf:
            karaf_stop_background()
        exit(-1)

    print(f"Running itest with {arg_list.test_iterations} iteration(s) and {arg_list.test_threads} thread(s)", flush=True)

    configured_env_path = join(itest_directory, 'UrlVariables_configured.postman_environment.json')
    copy(join(itest_directory, 'UrlVariables.postman_environment.json'), configured_env_path)
    with open(configured_env_path, "r") as configured_env_file:
        content = sub(r'("key":\s?"karaf_port",\n?\s*"value":\s?")\d+(")',
                      r"\g<1>" + str(karaf_port) + r"\g<2>",
                      configured_env_file.read())
    with open(configured_env_path, "w") as configured_env_file:
        configured_env_file.write(content)

    # model name is northwind, but collection name is Northwind
    _models = ["Northwind"] if models == ["northwind"] else models
    success = True
    i = 1
    for model in _models:
        if not run_itest(i, model):
            success = False
        i += 1
    return success


rmtree(itest_report_directory, ignore_errors=True)

models = []
if arg_list.northwind:
    models = ["northwind"]

if not arg_list.northwind:
    if not arg_list.no_build:
        if arg_list.model:
            models = build_models(arg_list.model)
        else:
            models = build_models()
    else:
        models = search_models(join(target_directory, "classes", "models"))
        # models = search_jar_with_models(models_directory)

if not arg_list.keep_karaf:
    if not arg_list.artifact_karaf:
        extract_karaf()
    else:
        unpack_artifact_karaf()


if not arg_list.northwind:
    if not arg_list.no_deploy:
        copy_package_to_deploy(models)
    else:
        models = search_models(join(target_directory, "classes", "models"))
        # models = search_jar_with_models(deploy_directory)
else:
    copy_northwind_deploy()

if not arg_list.without_karaf:
    if arg_list.ignore_test:
        karaf_start()
    else:
        karaf_start_background()

if not arg_list.ignore_test:
    if arg_list.model:
        models = str(arg_list.model).split(",")

    failed_itests = []
    itest_start_sec = time.time()
    result = itest_runner()
    itest_duration_sec = time.time() - itest_start_sec

    if not arg_list.without_karaf:
        karaf_stop_background()

    if not result:
        print(f"\n{red_color}TEST FAILED {time_format(itest_duration_sec)}{reset_color}\n"
              "Check itests/reports for further information", flush=True)
        if ci:
            failed_itests.sort()
            for file in failed_itests:
                print(f"{cross_mark} {red_color}{file}:{reset_color}\n", flush=True)
                with open(file, "r") as f:
                    print(f.read(), flush=True)
        exit(-1)
    print(f"\n{green_color}TEST SUCCEEDED {time_format(itest_duration_sec)}{reset_color}", flush=True)
