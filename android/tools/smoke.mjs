// Runs on the CI emulator against the debug build: offline load, saved data, restart, update, backup.
import { execFileSync } from "node:child_process";

const PKG = "com.ariful.ledgerarif.test";
const APK = process.argv[2];
const adb = (...a) => execFileSync("adb", a, { encoding: "utf8" }).trim();
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
function check(ok, what) {
  if (!ok) throw new Error("FAILED: " + what);
  console.log("PASS: " + what);
}

async function open() {
  adb("shell", "am", "start", "-W", "-n", `${PKG}/com.ariful.ledgerarif.MainActivity`);
  for (let i = 0; i < 60; i++) {
    await sleep(1000);
    try {
      const pid = adb("shell", "pidof", PKG);
      adb("forward", "tcp:9222", `localabstract:webview_devtools_remote_${pid}`);
      const pages = await (await fetch("http://127.0.0.1:9222/json")).json();
      const page = pages.find((p) => p.url.includes("index.html"));
      if (!page) continue;
      const ws = new WebSocket(page.webSocketDebuggerUrl);
      await new Promise((res, rej) => { ws.onopen = res; ws.onerror = rej; });
      let id = 0;
      const run = (expression) => new Promise((res, rej) => {
        const me = ++id;
        const on = (m) => {
          const d = JSON.parse(m.data);
          if (d.id !== me) return;
          ws.removeEventListener("message", on);
          if (d.result?.exceptionDetails) rej(new Error(JSON.stringify(d.result.exceptionDetails)));
          else res(d.result?.result?.value);
        };
        ws.addEventListener("message", on);
        ws.send(JSON.stringify({ id: me, method: "Runtime.evaluate",
          params: { expression, returnByValue: true, awaitPromise: true, userGesture: true } }));
      });
      if (await run("document.readyState === 'complete' && !!window.__ledgerHook")) return { run, ws };
      ws.close();
    } catch { /* app still starting */ }
  }
  throw new Error("FAILED: app page did not load");
}

const $ = (id) => `document.getElementById('${id}')`;
const saved = "JSON.parse(localStorage.getItem('et-entries-v1')||'[]')";
const restart = async () => { adb("shell", "am", "force-stop", PKG); await sleep(2000); return open(); };

adb("shell", "svc", "wifi", "disable");
adb("shell", "svc", "data", "disable");
adb("install", "-r", APK);

let app = await open();
check(await app.run("document.title.includes('JoyAriF')"), "page loads with no internet");
check(await app.run("document.fonts.load('700 16px \"Noto Serif Bengali\"','আয়').then(f=>f.length>0)"), "Bengali font works offline");
await app.run(`${$("et-amount")}.value='1234.5'; ${$("et-note")}.value='smoke'; ${$("et-add")}.click()`);
check(await app.run(`${saved}.length===1`), "entry added");
await sleep(3000);

app = await restart();
check(await app.run(`${saved}[0]?.amount===1234.5 && ${$("et-sum-in")}.textContent.includes('1,234.5')`), "data survives app restart");

adb("install", "-r", APK);
app = await restart();
check(await app.run(`${saved}.length===1`), "data survives installing an update");

await app.run(`${$("et-backup")}.click()`);
await sleep(4000);
const files = adb("shell", "ls", "/sdcard/Download");
const file = files.split(/\s+/).find((f) => f.startsWith("hisab-backup-"));
check(!!file, "Backup writes a file to Download");
const backup = JSON.parse(adb("shell", "cat", `/sdcard/Download/${file}`));
check(backup.app === "joyarif-hisab" && backup.entries.length === 1, "backup file has the data");
app.ws.close();
console.log("All checks passed");
process.exit(0);
