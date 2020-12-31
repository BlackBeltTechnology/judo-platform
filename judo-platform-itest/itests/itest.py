import os
import shlex
import shutil
import subprocess
import sys
from subprocess import PIPE

thread_count = 1
iteration_count = 1
file_directory = os.path.dirname(os.path.realpath(__file__))

# node
node_process = subprocess.Popen(["node", "-v"], stdout=PIPE, stderr=PIPE)
stdout, _ = node_process.communicate()
if node_process.returncode:
    print("node is not installed\nBefore running itests node must be installed")
    exit(-1)
else:
    print("node version:", stdout.decode("utf-8"))

# npm
npm_process = subprocess.Popen(["npm", "-v"], stdout=PIPE, stderr=PIPE)
stdout, _ = npm_process.communicate()
if npm_process.returncode:
    print("npm is not installed\nBefore running itests npm must be installed")
    exit(-1)
else:
    print("npm version:", stdout.decode("utf-8"))

# newman
newman_process = subprocess.Popen(["newman", "-v"], stdout=PIPE, stderr=PIPE)
stdout, _ = newman_process.communicate()
if newman_process.returncode:
    print("newman is not installed\nBefore running itests newman must be installed")
    exit(-1)
else:
    print("newman version:", stdout.decode("utf-8"))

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
    # "CRUD_Object_Relation_bidirectional_e2eStored", TODO JNG-1751, JNG-1789
    # "CRUD_Object_Relation_bidirectional_m2mMapped", TODO JNG-1751, JNG-1789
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


def test(collection_name: str):
    files = []
    processes = []
    failed_threads = []
    os.makedirs(f"{file_directory}/reports/{collection_name}")
    print(f"collection run started: {collection_name}", end="", flush=True)
    for i in range(thread_count):
        file = open(f"{file_directory}/reports/{collection_name}/{collection_name}_t{i}.txt", "wb")
        files.append(file)
        processes.append((i, subprocess.Popen(shlex.split(
            f"newman run {file_directory}/collections/{collection_name}.postman_collection.json -n {iteration_count} --timeout 180000"),
            stdout=file, stderr=file)))
    while processes:
        for tp in processes:
            t, p = tp
            if p.poll() is not None:
                if p.returncode:
                    failed_threads.append(t)
                processes.remove(tp)
    for files in files:
        files.close()
    completed = not len(failed_threads)
    mark = u"\u2713" if completed else u"\u292C"
    print(f"\r{mark} collection run {'completed' if completed else 'failed'}: {collection_name}", flush=True)
    if not completed and thread_count > 1:
        failed_threads.sort()
        print(f"\t failed threads: {failed_threads}", flush=True)
    return completed


shutil.rmtree(f"{file_directory}/reports", ignore_errors=True)
failed = False
arg_length = len(sys.argv)
if arg_length == 1:
    print(f"Run test on all collections with {iteration_count} iteration(s) on {thread_count} thread(s)")
    for collection in itest_list:
        if not test(collection): failed = True
elif arg_length == 2:
    cName = sys.argv[1]
    if cName not in itest_list and cName != "Northwind":
        print(f"{cName} (collection) does not exist or not included in available itests")
        exit(-1)
    print(f"Run test on {cName} with {iteration_count} iteration(s) on {thread_count} thread(s)")
    if not test(cName): failed = True
else:
    print("Invalid arguments: only 1 or less is accepted:", sys.argv)
    failed = True

print("\n")
if failed:
    print("ITEST FAILED")
    print(f"\nCheck test reports in {file_directory}/reports")
    exit(-1)
else:
    print("ITEST SUCCEEDED")
