# ফোনে YouTuber Sathi APK ইনস্টল ও ব্যবহার নির্দেশিকা (Mobile Install Guide)

> **Release Version:** `v1.1.0-rc.1` (`versionCode: 6`, Signed Release Candidate — Premium Glassmorphism + Team Management Edition)  
> **Release Download Page:** https://github.com/salmafirdaus7044-pixel/youtuber-sathi/releases/tag/v1.1.0-rc.1

## কীভাবে ডাউনলোড ও ইনস্টল করবেন (Android ফোন)

1. উপরের GitHub Release লিংকে ট্যাপ করুন।
2. **Assets** সেকশন থেকে `youtuber-sathi-v1.1.0-rc.1.apk` ফাইলটি ডাউনলোড করুন।
3. ডাউনলোড শেষ হলে ফাইলটিতে ট্যাপ করুন।
4. **"Install unknown apps"** পারমিশন চাইলে **Settings** → আপনার ব্রাউজার → **Allow from this source** অন করুন।
5. **Install** চেপে সম্পন্ন করুন। *(আগের `v1.0.0-beta.1` ইনস্টল করা থাকলেও একই Signing Key হওয়ায় সরাসরি আপডেট হয়ে যাবে।)*

## প্রথমবার খুলে যা দেখতে পাবেন

1. **Welcome & Progressive Permissions Setup:** Notification, Location, Camera ও Photos/Media প্রতিটি পারমিশনের কাজ সহজ বাংলায় বোঝানো আছে। আপনি আলাদাভাবে **Allow** বা **Skip** করতে পারবেন।
2. **Mandatory Glassmorphism Sign-In Screen:** লগইন ছাড়া কেউ অ্যাপের ভেতরে ঢুকতে পারবে না।

## পূর্ণ লাইভ `v1.0.0` / `v1.1.0` Production চালু করতে যে ৪টি এককালীন কাজ বাকি

1. **Firebase Console-এ Release SHA-1 যোগ করে `google-services.json` রিফ্রেশ করা** (এখন `google-services.json`-এ `oauth_client` খালি থাকায় Google Sign-In বোতাম বন্ধ রাখা আছে — কোনো ভুয়া লগইন বাইপাস নেই):
   - **SHA-1:** `BE:1B:33:E4:44:34:BC:FE:3A:4C:6D:26:83:9A:B2:2E:58:F0:54:C6`
2. **Cloud Run ব্যাকএন্ড ডেপ্লয় করা** (`API_BASE_URL` সেট করা — Team Activation FCM Push, Trends, Places, YouTube ও AI এর জন্য)।
3. **Google Places Server Key IP সিদ্ধান্ত** (ফ্রি Starter Tier কী নাকি বিলিংসহ static IP)।
4. **YouTube OAuth 2.0 Client** (আপনার ফোনে লগইন না থাকা **অন্য Google Account** দিয়ে চ্যানেল সিলেক্ট ও অনুমোদনের জন্য `prompt=select_account consent` তৈরি আছে) ও **`GEMINI_API_KEY`** (Google AI Studio থেকে)।
