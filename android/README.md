# Ledger AriF — Android APK

Package ID: `com.ariful.ledgerarif` (কখনো বদলাবেন না)

## ১. ফাইল Repository-তে তোলা (কম্পিউটার থেকে)
1. ZIP খুলুন। ভেতরে `android` ও `.github` ফোল্ডার আছে (Mac-এ লুকানো ফোল্ডার দেখতে Cmd+Shift+.)।
2. GitHub → Ledger-AriF → **Add file → Upload files**।
3. দুটি ফোল্ডার একসাথে টেনে আনুন → **Commit changes** (main branch)।
4. `.github/workflows/build-apk.yml` আছে কি না মিলিয়ে নিন। না থাকলে **Add file → Create new file**-এ ঐ নাম লিখে ভেতরের লেখা paste করুন।

## ২. Signing Key (মাত্র একবার)
কম্পিউটার (Git Bash/Linux/Mac, JDK লাগবে) অথবা Termux (`pkg install openjdk-17`)-এ:

    cd android/tools && sh make-keystore.sh

পাসওয়ার্ড চাইলে শক্ত পাসওয়ার্ড দিন। তারপর GitHub → **Settings → Secrets and variables → Actions → New repository secret**:

| নাম | মান |
|---|---|
| `KEYSTORE_BASE64` | `keystore.base64.txt`-এর সম্পূর্ণ লেখা |
| `KEYSTORE_PASSWORD` | আপনার পাসওয়ার্ড |
| `KEY_ALIAS` | `ledgerarif` |
| `KEY_PASSWORD` | একই পাসওয়ার্ড |

- `ledger-arif.jks` ও পাসওয়ার্ড দুই জায়গায় সংরক্ষণ করুন। হারালে আর আপডেট দেওয়া যাবে না।
- Keystore কখনো Repository-তে তুলবেন না, কাউকে পাঠাবেন না।

## ৩. Build ও ডাউনলোড
1. **Actions → Build Android APK → Run workflow**।
2. সবুজ টিক এলে ঐ run খুলে নিচে **Artifacts → Ledger-AriF-APK** নামান (GitHub-এ login থাকতে হবে)।
3. ZIP খুললে APK পাবেন।

`Ledger-AriF-TEST.apk` এলে বুঝবেন Secrets দেওয়া হয়নি। এতে আসল হিসাব রাখবেন না।

## ৪. ইনস্টল
APK ট্যাপ করুন → চাইলে "Install unknown apps" অনুমতি দিন → Install।
২০২৭ সালে Google-এর developer verification সব দেশে চালু হওয়ার কথা। তখন অতিরিক্ত ধাপ বা ফ্রি developer registration লাগতে পারে।

## ৫. ওয়েবের হিসাব APK-তে আনা
ওয়েব ও APK-র ডেটা আলাদা, নিজে থেকে sync হয় না।
1. ওয়েব অ্যাপে admin খুলে **Data & Storage → Backup**।
2. APK-তে admin খুলে **Data & Storage → Upload** → ঐ ফাইল বাছুন → **যোগ করুন**।
3. মোট হিসাব মিলিয়ে নিন। মেলার আগে ওয়েবের ডেটা মুছবেন না।

## ৬. আপডেট
- `index.html` বদলে commit করলে নতুন APK নিজে থেকে build হবে। পুরোনোটির **উপরে** install করুন।
- **আগে uninstall বা Clear data করবেন না**, করলে হিসাব মুছে যাবে।
- আপডেটের আগে Backup নিন।

## অফলাইন
APK-র Internet permission নেই। হিসাব, ঋণ, Crypto, Backup, Upload ও ফন্ট সবই ভেতরে থাকে।
Android-এর Google Backup চালু থাকলে অ্যাপের ডেটা আপনার Google অ্যাকাউন্টে কপি হতে পারে।
