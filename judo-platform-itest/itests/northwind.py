import os
import shlex
import shutil
import subprocess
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

# Newman
newman_process = subprocess.Popen(["newman", "-v"], stdout=PIPE, stderr=PIPE)
stdout, _ = newman_process.communicate()
if newman_process.returncode:
    print("newman is not installed\nBefore running itests newman must be installed")
    newman_install_process = subprocess.Popen(shlex.split("npm install newman"))
    newman_install_process.communicate()
    if newman_install_process.returncode:
        print("Failed to install newman\n")
        exit(-1)
else:
    print("newman version:", stdout.decode("utf-8"))


def test(collection_name: str):
    processes = []
    completed = True
    os.mkdir(f"{file_directory}/reports/{collection_name}")
    print(f"Collection run started: {collection_name}")
    for i in range(thread_count):
        processes.append((i, subprocess.Popen(shlex.split(
            f"newman run {file_directory}/collections/{collection_name}.postman_collection.json -n {iteration_count} --timeout 180000"),
            stdout=PIPE, stderr=PIPE)))
        print(f"\tstarted thread<{i}>")
    print(f"\t-------------------")
    while processes:
        for tp in processes:
            t, p = tp
            if p.poll() is not None:
                if p.returncode:
                    print(f"\tfailed thread<{t}>")
                    completed = False
                else:
                    print(f"\tcompleted thread<{t}>")
                o, e = p.communicate()
                with open(f"{file_directory}/reports/{collection_name}/{collection_name}_t{t}.txt", "wb") as f:
                    if o: f.write(o)
                    if e: f.write(e)
                processes.remove(tp)
    print(f"Collection run {'completed' if completed else 'failed'}: {collection_name}\n")
    return completed


shutil.rmtree(f"{file_directory}/reports", ignore_errors=True)
os.mkdir(f"{file_directory}/reports")

if not test("Northwind"):
    print("ITEST FAILED")
    print(f"Check test reports in {file_directory}/reports")
    exit(-1)
else:
    print("ITEST SUCCEEDED")
