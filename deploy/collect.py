"""상품을 새로 수집해 공개 사이트에 반영한다. 저장소 맨 위에서 `pnpm collect`.

로컬 API가 꺼져 있으면 켜서 쓰고 끝나면 끈다. 이미 켜져 있으면 그것을 쓰고 그대로 둔다.
쇼핑몰 하나만 하려면 `pnpm collect artplex`. 도중에 멈추려면 Ctrl+C.
"""
import json
import os
import pathlib
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parents[1]
API_DIR = ROOT / "apps/api"
PORT = os.environ.get("SERVER_PORT", "8080")
BASE = f"http://localhost:{PORT}"


def admin_token():
    if os.environ.get("CRAWLER_ADMIN_TOKEN"):
        return os.environ["CRAWLER_ADMIN_TOKEN"]
    for line in (API_DIR / ".env").read_text().splitlines():
        if line.startswith("CRAWLER_ADMIN_TOKEN="):
            return line.partition("=")[2].strip().strip("\"'")
    sys.exit("apps/api/.env에 CRAWLER_ADMIN_TOKEN이 없습니다.")


def call(path, method="GET"):
    request = urllib.request.Request(BASE + path, method=method, headers={"X-Admin-Token": TOKEN})
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.load(response)


def is_up():
    try:
        call("/actuator/health")
        return True
    except OSError:
        return False


def output(*command):
    return subprocess.run(command, cwd=ROOT, capture_output=True, text=True).stdout.strip()


def warn_if_old():
    """켜 둔 API가 마지막으로 고친 코드보다 먼저 켜졌으면 새 쇼핑몰을 모른다."""
    pid = output("lsof", "-nP", f"-tiTCP:{PORT}", "-sTCP:LISTEN").split("\n")[0]
    started = output("env", "LC_ALL=C", "ps", "-o", "lstart=", "-p", pid) if pid else ""
    changed = output("git", "log", "-1", "--format=%ct", "--", "apps/api")
    if started and changed and time.mktime(time.strptime(started)) < int(changed):
        sys.exit("켜져 있는 API가 예전 코드입니다. 그 창에서 Ctrl+C로 끄고 다시 실행하세요. API는 알아서 켭니다.")


def start_api():
    print("API를 켜는 중", flush=True)
    subprocess.run(["./gradlew", "-q", "bootJar"], cwd=API_DIR, check=True)
    built = max((API_DIR / "build/libs").glob("*-SNAPSHOT.jar"), key=lambda p: p.stat().st_mtime)
    # 도는 동안 누가 다시 빌드하면 빌드한 파일이 덮어써져 프로그램이 망가진다. 복사본으로 돌린다.
    jar = API_DIR / "data/collect.jar"
    shutil.copyfile(built, jar)
    log = open(API_DIR / "data/collect.log", "w")
    # Ctrl+C를 여기서 받아 차례로 끄도록 따로 띄운다.
    api = subprocess.Popen(["java", "-jar", str(jar)], cwd=API_DIR, stdout=log, stderr=log, start_new_session=True)
    for _ in range(120):
        if api.poll() is not None:
            sys.exit(f"API가 켜지지 않았습니다. 기록: {log.name}")
        if is_up():
            return api
        time.sleep(1)
    api.terminate()
    sys.exit(f"API가 켜지지 않았습니다. 기록: {log.name}")


def runs():
    return call("/api/admin/crawl/runs")


def collect(source):
    before = max((r["id"] for r in runs()["runs"]), default=0)
    try:
        call("/api/admin/crawl" + (f"?source={urllib.parse.quote(source)}" if source else ""), "POST")
    except urllib.error.HTTPError as error:
        if error.code != 409:
            sys.exit(f"수집을 시작하지 못했습니다 ({error.code}). 쇼핑몰 이름을 확인하세요.")
        print("이미 수집하는 중이라 끝나기를 기다립니다.")
        before -= 1  # 지금 읽는 쇼핑몰부터 보여준다
    begin, shown, failed, misses = time.time(), {}, 0, 0
    while True:
        try:
            state, misses = runs(), 0
        except OSError:
            misses += 1
            if misses > 5:
                sys.exit("API가 꺼졌습니다. 다시 실행하세요.")
            time.sleep(10)
            continue
        for run in sorted(state["runs"], key=lambda r: r["id"]):
            if run["id"] <= before or shown.get(run["id"]) == run["status"]:
                continue
            shown[run["id"]] = run["status"]
            clock = time.strftime("%H:%M")
            if run["status"] == "RUNNING":
                print(f"{clock}  {run['source']} 읽는 중", flush=True)
            else:
                ok = run["status"] == "SUCCEEDED"
                failed += not ok
                print(f"{clock}  {run['source']} {'완료 ' + format(run['itemCount'], ',') + '개' if ok else '실패'}", flush=True)
        if not state["running"]:
            break
        time.sleep(5)
    print(f"수집 끝 ({round((time.time() - begin) / 60)}분)")
    return failed


def notify(message):
    """맥 알림 센터에 띄운다. 알림을 꺼 두었으면 조용히 지나간다."""
    script = 'on run argv\ndisplay notification (item 1 of argv) with title "서브월드" sound name "Glass"\nend run'
    subprocess.run(["osascript", "-e", script, message], capture_output=True)


def published(since):
    status = call("/api/admin/publish")
    if not status["finishedAt"] or status["finishedAt"] < since:
        print("공개 사이트에는 반영하지 않았습니다. apps/api/.env에 PUBLISH_DB_URL이 없습니다.")
        notify("수집은 끝났지만 사이트에 반영하지 않았습니다.")
        return False
    if status["error"]:
        notify("사이트 반영에 실패했습니다. 터미널을 확인하세요.")
        print(f"공개 사이트 반영 실패: {status['error']}\n모은 상품은 남아 있습니다. API를 켜고 deploy/publish.sh로 다시 보낼 수 있습니다.")
        return False
    message = f"공개 사이트에 반영했습니다. 바뀐 상품 {status['changed']['product']:,}개"
    print(message)
    notify(message)
    return True


TOKEN = admin_token()
api = None
# 이 명령이 도는 동안 맥이 잠들지 않게 한다. 덮개를 닫으면 잠들 수 있다.
awake = subprocess.Popen(["caffeinate", "-i", "-w", str(os.getpid())])
try:
    if is_up():
        warn_if_old()
    else:
        api = start_api()
    since = time.strftime("%Y-%m-%dT%H:%M:%S", time.gmtime())
    failed = collect(sys.argv[1] if len(sys.argv) > 1 else None)
    done = published(since)
    if failed:
        print(f"쇼핑몰 {failed}곳은 실패했습니다. 다음에 다시 돌리면 됩니다.")
    code = 0 if done and not failed else 1
except SystemExit as stop:
    if isinstance(stop.code, str):
        notify(stop.code)
    raise
except KeyboardInterrupt:
    print("\n멈췄습니다. 여기까지 모은 상품은 이 컴퓨터에 남아 있습니다.")
    code = 130
finally:
    if api and api.poll() is None:
        api.terminate()
        api.wait(timeout=30)
    awake.terminate()
sys.exit(code)
