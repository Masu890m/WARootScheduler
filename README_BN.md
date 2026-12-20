# WA Root Scheduler (Termux + GitHub Actions রেডি)

এই প্রজেক্টে **মেসেজ + ছবি (ক্যাপশনসহ)** ব্যক্তিগত নম্বর ও WhatsApp গ্রুপে শিডিউল করার সুবিধা এবং **GitHub Actions** দিয়ে অটোমেটিক `.apk` বিল্ড করার ওয়ার্কফ্লো (`.github/workflows/build-apk.yml`) যুক্ত করা আছে।

## Termux + GitHub দিয়ে APK বিল্ড করার ধাপ

1. **GitHub-এ নতুন রিপোজিটরি তৈরি করুন:**
   - GitHub-এ লগইন করে একটি নতুন (Public বা Private) রিপোজিটরি বানান, যেমন `WARootScheduler`।

2. **Termux-এ প্রয়োজনীয় টুল ইনস্টল করুন:**
   ```bash
   pkg update && pkg install -y git unzip
   termux-setup-storage
   ```

3. **Zip ফাইল আনজিপ করে ফোল্ডারে ঢুকুন:**
   ```bash
   unzip ~/storage/downloads/WARootScheduler-GitHub-Termux.zip -d ~
   cd ~/WARootScheduler
   ```

4. **Git সেটআপ করে GitHub-এ পুশ করুন:**
   ```bash
   git init
   git branch -M main
   git add .
   git commit -m "Initial commit with image support and GitHub Actions"
   git remote add origin https://github.com/<আপনার-ইউজারনেম>/WARootScheduler.git
   git push -u origin main
   ```
   *(পাসওয়ার্ড চাইলে GitHub Personal Access Token ব্যবহার করুন।)*

5. **APK ডাউনলোড করুন:**
   - GitHub রিপোজিটরির **Actions** ট্যাবে যান।
   - `Build Android APK` রানটি শেষ হলে (সবুজ টিক চিহ্ন এলে) সেটিতে ক্লিক করুন।
   - নিচে **Artifacts** সেকশন থেকে `WARootScheduler-debug-apk` ডাউনলোড করে আনজিপ করলেই `app-debug.apk` পেয়ে যাবেন!

## ফোনে সেটআপ
1. APK ইনস্টল করে **Root চেক** বাটনে চাপ দিন এবং Magisk/KernelSU অনুমতি দিন।
2. **Accessibility** বাটনে চাপ দিয়ে `WA Root Scheduler` চালু করুন।
3. **ব্যাটারি অপটিমাইজেশন বন্ধ করুন** বাটনে চাপ দিয়ে Allow দিন।
4. Android 12+ হলে প্রথমবার শিডিউল করার সময় **Exact Alarm** অনুমতি দিন।
