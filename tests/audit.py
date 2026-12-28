"""Check the release manifest and bytecode for regressions in offline operation."""
import re,sys,subprocess,zipfile,tempfile,pathlib
apk=sys.argv[1]
def run(*args):
    return subprocess.check_output(args,text=True,errors="replace")
perms=set(re.findall(r"uses-permission[^:]*: name='([^']+)'",run("aapt","dump","permissions",apk)))
allowed={"android.permission."+s for s in (
    "CAMERA","SYSTEM_ALERT_WINDOW","FOREGROUND_SERVICE","FOREGROUND_SERVICE_CAMERA",
    "FOREGROUND_SERVICE_SPECIAL_USE","POST_NOTIFICATIONS","RECEIVE_BOOT_COMPLETED")}
allowed.update({"android.car.permission.READ_CAR_EXTERIOR_LIGHTS","android.car.permission.CAR_POWERTRAIN"})
if perms!=allowed:
    raise SystemExit("Review permission changes: "+str(perms^allowed))
with zipfile.ZipFile(apk) as z, tempfile.TemporaryDirectory() as temp:
    if [n for n in z.namelist() if n.endswith((".dex",".so",".jar"))]!=["classes.dex"]:
        raise SystemExit("Review additional code payload")
    dex=z.read("classes.dex")
    for s in (b"http://",b"https://",b"setIntProperty",b"setBooleanProperty",b"setFloatProperty",b"DexClassLoader"):
        if s in dex: raise SystemExit("Review reference: "+repr(s))
    path=pathlib.Path(temp)/"classes.dex"
    path.write_bytes(dex)
    classes=re.findall(r"Class descriptor\s*:\s*'([^']+)'",run("dexdump",str(path)))
    if not classes or any(not c.startswith("Lcom/zeekrview/parked/") for c in classes):
        raise SystemExit("Review class namespaces")
print("PASS release checks:",len(perms),"permissions,",len(classes),"classes, no embedded web URLs or known vehicle setter references")
