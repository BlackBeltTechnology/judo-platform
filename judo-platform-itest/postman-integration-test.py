import re
from argparse import ArgumentParser
from os import makedirs, environ, listdir
from os.path import join, normpath, dirname, realpath
from shlex import split
from shutil import rmtree, copytree, copy
from subprocess import PIPE, Popen, TimeoutExpired
from time import sleep
from urllib.request import urlopen

file_directory = dirname(realpath(__file__))
karaf_directory = join(file_directory, ".karaf")
itest_directory = join(file_directory, "itests")
itest_collection_directory = join(itest_directory, "collections")
itest_report_directory = join(itest_directory, "reports")

tick_mark = u"\u2713"
cross_mark = u"\u292C"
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


def loading(loading_message: str, loading_speed_sec=0.1):
    global animation_index
    print(f"{animation_symbols[animation_index]} {loading_message}\r", end="", flush=True)
    animation_index = (animation_index + 1) % len(animation_symbols)
    sleep(loading_speed_sec)


line = ""
for _ in range(100): line += " "


def clean_line():
    print(line + "\r", end="", flush=True)


itest_list = [
    "CRUD_Object",
    "CRUD_Object_Attribute",
    "CRUD_Object_Inheritance_abstract",
    "CRUD_Object_Inheritance_diamond",
    "CRUD_Object_Inheritance_mixin_mapped",
    "CRUD_Object_Inheritance_mixin_unmapped",
    "CRUD_Object_Inheritance_multilevel",
    "CRUD_Object_Inheritance_multiparent",
    "CRUD_Object_Inheritance_normal",
    "CRUD_Object_MappingFilter",
    "CRUD_Object_Operation_initializer",
    "CRUD_Object_Operations_collection",
    "CRUD_Object_Operations_newcrud",
    # "CRUD_Object_Operations_single", TODO JNG-1713
    # "CRUD_Object_Relation_bidirectional_e2eStored", TODO JNG-1751
    # "CRUD_Object_Relation_bidirectional_m2mMapped", TODO JNG-1751
    "CRUD_Object_Relation_e2eComposition",
    "CRUD_Object_Relation_e2eDerived",
    "CRUD_Object_Relation_e2eDerivedAggregation",
    "CRUD_Object_Relation_e2eStored",
    "CRUD_Object_Relation_m2mDerived",
    "CRUD_Object_Relation_m2mDerivedAggregation",
    "CRUD_Object_Relation_m2mMapped",
    "CRUD_Object_Relation_m2mMappedAggregateComposition",
    "CRUD_Object_Relation_m2mMappedAggregateDerivedAssociation",
    "CRUD_Object_Relation_m2mMappedAggregation",
    "CRUD_Object_Relation_m2mMappedComposition",
    "CRUD_Object_Relation_m2mMappedDerivedAssociation",
    "CRUD_Object_TargetDefined",
    "CRUD_Special_MeasureFilter",
    "CRUD_Special_PartialUpdate",
    "CRUD_Special_QuerySortAndFilter",
]


def wait_for_process(title: str, process: Popen, timeout_sec: float) -> int:
    try:
        process.communicate(timeout=timeout_sec)
        return process.returncode
    except KeyboardInterrupt:
        print(f"\n{title}: process ({process.pid}) interrupted", flush=True)
        process.kill()
        return -1
    except TimeoutExpired:
        print(f"\n{title}: process ({process.pid}) timed out", flush=True)
        process.kill()
        return -1


def check_version_of(executable: str):
    print(f"Checking version of {executable}...\r", end="", flush=True)
    vp = Popen(split(f"{executable} -v"), stdout=PIPE, stderr=PIPE)
    try:
        stdout, _ = vp.communicate(timeout=5)
        if vp.returncode:
            print(f" {cross_mark} Checking version of {executable}...", flush=True)
            print(f"{executable} is not installed\nBefore running itests {executable} must be installed\n", flush=True)
            exit(-1)
        else:
            print(f" {tick_mark} Checking version of {executable}...", flush=True)
            print(f"{executable} version:", stdout.decode("utf-8"), flush=True)
    except KeyboardInterrupt:
        print(f"{executable}: process ({vp.pid}) interrupted", flush=True)
        vp.kill()
        exit(-1)
    except TimeoutExpired:
        print(f" {cross_mark} Checking version of {executable}...", flush=True)
        print(f"Process ({vp.pid}) to get version of {executable} timed out", flush=True)
        vp.kill()
        exit(-1)


# 1. setup
arg = ArgumentParser(description="Postman Integration Test Runner")

build_group = arg.add_mutually_exclusive_group()
build_group.add_argument("--cache", action="store_true",
                         help="Use previously built model(s). WARNING: if requested models are different it leads to invalid testing")
build_group_2 = build_group.add_argument_group()
build_group_2.add_argument("-c", "--clean", action="store_true", help="Clean build parent project and clean .karaf directory")
build_group_2.add_argument("-k", "--kclean", action="store_true", help="Clean .karaf directory")

test_group = arg.add_mutually_exclusive_group()
test_group.add_argument("-d", "--deploy", action="store_true", help="Do not run itest, only deploy model with full log")
test_group.add_argument("-i", "--itest", action="store_true", help="Deploy and run itest")

model_group = arg.add_mutually_exclusive_group()
model_group.add_argument("-m", "--model", action="store", help="Build only given model")
model_group.add_argument("-a", "--all", action="store_true", help="Build all models")
model_group.add_argument("-n", "--northwind", action="store_true", help="Test Northwind. Not supported yet!")

arg.add_argument("--iteration", default=1, action="store", help=f"Set the number of iterations in tests. Default is 1")
arg.add_argument("--thread", default=1, action="store", help=f"Set the number of threads in tests. Default is 1")

arg_list = arg.parse_args()

if arg_list.model and arg_list.model not in itest_list:
    print(f"{arg_list.model} collection does not exist or not in itest collections", flush=True)
    exit(-1)

if arg_list.iteration and int(arg_list.iteration) < 1:
    print(f"invalid number of iterations: {arg_list.iteration}", flush=True)
    exit(-1)

if arg_list.thread and int(arg_list.thread) < 1:
    print(f"invalid number of threads: {arg_list.thread}", flush=True)
    exit(-1)

if arg_list.northwind and arg_list.cache:
    print("Northwind model cannot be loaded from cache", flush=True)
    exit(-1)

print("\nPostman Integration Test\n", flush=True)
check_version_of("mvn")
check_version_of("node")
check_version_of("npm")
check_version_of("newman")
sleep(2)

environ["JUDO_STARTUP_FEATURE"] = "judo-platform-all"
environ["JUDO_PLATFORM_MODEL_PIPELINE"] = "all-in-bundle"
environ["JUDO_PLATFORM_KEYCLOAK_MANAGEMENT_ENABLED"] = "false"
environ["JUDO_PLATFORM_USER_MANAGER_ENABLED"] = "false"
environ["JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL"] = "https://sso.judo.technology/auth"
environ["JUDO_PLATFORM_KEYCLOAK_DEFAULT_PASSWORD_POLICY"] = "SAME_EMAIL"
environ["JUDO_PLATFORM_IDENTIFIER_SIGNER_SECRET"] = "c85830cff937442bf5993cb8f6279122cf619685802557db881c8a16825c92b33474697015ae9c50fd441c9d950d2f4c70b2ec01c17e218c93625a456997ce4c"
environ["JUDO_PLATFORM_CXF_LOGGING_ENABLED"] = "true"
environ["JUDO_PLATFORM_CXF_METRICS_ENABLED"] = "true"
try:
    _ = environ["CI"]
    ci = True
    maven_xml = "-s " + join(environ["WERCKER_ROOT"], ".maven.xml")
    print("Maven environment variables found. .maven.xml is now used with mvn", flush=True)
except:
    ci = False


def parent_clean_install():
    print("\nClean install parent project...", flush=True)
    bp = Popen(split(f"mvn clean install -Dmaven.test.skip -f {normpath(join(file_directory, '..', 'pom.xml'))} {maven_xml if ci else ''}"))
    if wait_for_process("Build parent project", bp, 600): exit(-1)


def extract_karaf():
    print("\nUnpack karaf and copy to itest project...", flush=True)

    rmtree(karaf_directory, ignore_errors=True)
    try:
        makedirs(karaf_directory)
    except:
        print("Unable to crate .karaf directory", flush=True)
        exit(-1)

    karaf_target = normpath(join(file_directory, "..", "judo-platform-karaf-offline", "target"))
    karaf_tar_gz = None
    target_file_regexp = re.compile("judo-platform-karaf-offline-.*?\\.tar\\.gz")
    karaf_target_list = listdir(karaf_target)
    i = 0
    while i < len(listdir(karaf_target)) and not karaf_tar_gz:
        if target_file_regexp.match(karaf_target_list[i]):
            karaf_tar_gz = join(karaf_target, karaf_target_list[i])
        i += 1

    if karaf_tar_gz is None:
        print("Karaf package cannot be found", flush=True)
        exit(-1)

    unpack = Popen(split(f"tar xvvzf {karaf_tar_gz} -C {karaf_directory} --strip-components=1"), stdin=None)
    if wait_for_process("Unpacking karaf", unpack, 60): exit(-1)

    assembly_etc = normpath(join(file_directory, "..", "judo-platform-karaf-offline", "target", "assembly", "etc"))
    karaf_etc = join(karaf_directory, 'etc')
    rmtree(karaf_etc, ignore_errors=True)
    try:
        copytree(assembly_etc, karaf_etc)
    except:
        print("Unable to copy assembly/etc to .karaf directory", flush=True)
        exit(-1)


def build_all_model():
    print("\nBuild all itest models...", flush=True)

    maven_build = Popen(split(f"mvn clean install -P generate-all-itest-models -f {join(file_directory, 'pom.xml')} {maven_xml if ci else ''}"))
    if wait_for_process("Build all itest models", maven_build, 600): exit(-1)

    model_names = ""
    for model_name in itest_list:
        model_names += f"name={model_name},"
    model_names = model_names[:-1]
    maven_package = Popen(split(f"mvn install -Pcopy-and-package -Dmodel-names-list={model_names} -f {join(file_directory, 'pom.xml')} {maven_xml if ci else ''}"))
    if wait_for_process("Package all itest models", maven_package, 60): exit(-1)


def build_spec_model():
    print("\nBuild specific model...", flush=True)

    maven_build = Popen(split(f"mvn clean install -P generate-specific-itest-model -D model-name={arg_list.model} "
                              f"-f {join(file_directory, 'pom.xml')} {maven_xml if ci else ''}"))
    if wait_for_process(f"Build {arg_list.model} itest model", maven_build, 120): exit(-1)

    maven_package = Popen(split(f"mvn install -Pcopy-and-package -Dmodel-names-list=name={arg_list.model} "
                                f"-f {join(file_directory, 'pom.xml')} {maven_xml if ci else ''}"))
    if wait_for_process("Package all itest models", maven_package, 60): exit(-1)


def copy_package_to_deploy():
    print("\nCopy packed model(s) into .karaf/deploy...\r", end="", flush=True)

    build_target = normpath(join(file_directory, "target"))
    packed_models = None
    packed_models_regexp = re.compile("judo-platform-itest-.*?\\.jar")
    build_target_list = listdir(build_target)
    i = 0
    while i < len(listdir(build_target)) and not packed_models:
        if packed_models_regexp.match(build_target_list[i]):
            packed_models = join(build_target, build_target_list[i])
        i += 1

    if packed_models is None:
        print("Packed models cannot be found", flush=True)
        exit(-1)

    deploy_directory = join(karaf_directory, "deploy")
    rmtree(deploy_directory, ignore_errors=True)
    try:
        makedirs(deploy_directory)
        copy(packed_models, deploy_directory)
    except:
        clean_line()
        print(f" {cross_mark} Copy packed model(s) into .karaf/deploy", flush=True)
        print("Unable to copy packed model to deploy directory", flush=True)
        exit(-1)

    clean_line()
    print(f" {tick_mark} Copy packed model(s) into .karaf/deploy", flush=True)


def karaf_start():
    print("\nStarting karaf...\r", end="", flush=True)

    karaf_run = Popen(split(f"{join(karaf_directory, 'bin', 'karaf')} run clean debug"))
    if wait_for_process("Karaf", karaf_run, 3600): exit(-1)


def karaf_stop_background():
    print("\nStopping karaf...\r", end="", flush=True)

    karaf_stop = Popen(join(karaf_directory, 'bin', 'stop'), stdout=PIPE, stderr=PIPE)
    if wait_for_process("Stopping karaf", karaf_stop, 10):
        print(f"\n {cross_mark} Unable to stop karaf", flush=True)
        stdout, stderr = karaf_stop.communicate()
        print(stdout.decode('utf-8'), stderr.decode('utf-8'), flush=True)
        exit(-1)
    print(f" {tick_mark} Stopping karaf", flush=True)


def karaf_start_background(to_deploy: [str]):
    print("\nStarting karaf in background...\r", end="", flush=True)

    karaf_start_p = Popen(split(f"{join(karaf_directory, 'bin', 'start')} clean debug"), stdout=PIPE, stderr=PIPE)
    if wait_for_process("Karaf", karaf_start_p, 10):
        print(f"\n {cross_mark} Unable to start karaf in background", flush=True)
        stdout, stderr = karaf_start_p.communicate()
        print(stdout.decode('utf-8'), stderr.decode('utf-8'), flush=True)
        exit(-1)

    print(f" {tick_mark} Starting karaf in background\n", flush=True)

    done = 0
    try_count = 0
    max_try = 90
    while done < len(to_deploy) and try_count < max_try:
        done = 0
        for cname in to_deploy:
            try:
                if urlopen(f"http://localhost:8181/api-spec/{cname}").status == 200: done += 1
            except:
                pass
        try_count += 1
        try_remaining = max_try - try_count
        for i in range(10): loading(f"deploying models... {try_remaining} ")
    clean_line()

    if len(to_deploy) == done:
        print(f" {tick_mark} deploying models", flush=True)
        wait_sec = 30
        for i in range(1, wait_sec*10+1):
            loading(f"wait for stable karaf... {(wait_sec*10 - i) // 10} ")
        clean_line()
    else:
        print(f" {cross_mark} deploying models", flush=True)
        print("Model(s) couldn't be deployed in the given time.\n"
              "Check .karaf/data/log/karaf.log for further information")
        karaf_stop_background()
        exit(-1)


def run(collection_name: str) -> bool:
    global animation_index
    files = []
    processes = []
    failed_threads = []
    makedirs(join(itest_report_directory, collection_name))
    print(f"collection run started: {collection_name}\r", end="", flush=True)
    for i in range(int(arg_list.thread)):
        file = open(join(itest_report_directory, collection_name, f"{collection_name}_t{i}.txt"), "wb")
        files.append(file)
        processes.append((i, Popen(split(f"newman run {join(itest_collection_directory, collection_name + '.postman_collection.json')} "
                                         f"-n {arg_list.iteration} --timeout 180000"), stdout=file, stderr=file)))
    while processes:
        for tp in processes:
            t, p = tp
            if p.poll() is not None:
                if p.returncode:
                    failed_threads.append(t)
                processes.remove(tp)
        loading(f"collection run started: {collection_name}...")
    for files in files:
        files.close()
    completed = not len(failed_threads)
    clean_line()
    print(
        f" {tick_mark if completed else cross_mark} collection run {'completed' if completed else 'failed'}: {collection_name}",
        flush=True)
    if not completed and int(arg_list.thread) > 1:
        failed_threads.sort()
        print(f"\t failed threads: {failed_threads}", flush=True)
    return completed


def itest_runner(to_deploy: [str]) -> bool:
    print(f"\nRunning itest with {arg_list.iteration} iteration(s) and {arg_list.thread} thread(s)", flush=True)

    if to_deploy == ["northwind"]:
        to_deploy = ["Northwind"]  # model name is northwind, but collection name is Northwind

    rmtree(itest_report_directory, ignore_errors=True)
    success = True
    for itest in to_deploy:
        if not run(itest): success = False
    return success


# 2. project build
if arg_list.clean:
    rmtree(itest_report_directory, ignore_errors=True)
    rmtree(karaf_directory, ignore_errors=True)
    parent_clean_install()

if arg_list.kclean:
    rmtree(itest_report_directory, ignore_errors=True)
    extract_karaf()

# 3. model build
if (arg_list.all or arg_list.model) and not arg_list.cache:
    if arg_list.all:
        build_all_model()
    elif arg_list.model:
        build_spec_model()
    copy_package_to_deploy()

# 4. deploy
if arg_list.deploy and (arg_list.model or arg_list.all or arg_list.northwind or arg_list.cache):
    if arg_list.northwind:
        environ["JUDO_STARTUP_FEATURE"] = "judo-platform-example-northwind-esm"
        if not arg_list.kclean: extract_karaf()
    karaf_start()
elif arg_list.itest and (arg_list.model or arg_list.all or arg_list.northwind):
    if arg_list.model:
        models = [arg_list.model]
    elif arg_list.all:
        models = itest_list
    else:
        environ["JUDO_STARTUP_FEATURE"] = "judo-platform-example-northwind-esm"
        if not arg_list.kclean: extract_karaf()
        models = ["northwind"]

    karaf_start_background(models)

    # 5. run itests
    result = itest_runner(models)

    karaf_stop_background()

    if not result:
        print(f"\nITEST FAILED", flush=True)
        print("Check itests/reports for further information", flush=True)
        exit(-1)
    print(f"\nITEST SUCCEEDED", flush=True)
