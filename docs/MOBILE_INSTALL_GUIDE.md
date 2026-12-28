# ফোনে YouTuber Sathi APK ইনস্টল ও ব্যবহার নির্দেশিকা (Mobile Install Guide)

> **Release Version:** `v1.0.0-beta.1` (Complete Code + Signed APK — Pre-Live-API-Connection)  
> **Release Download Page:** https://github.com/salmafirdaus7044-pixel/youtuber-sathi/releases/tag/v1.0.0-beta.1

## কীভাবে ডাউনলোড ও ইনস্টল করবেন (Android ফোন)

1. উপরের GitHub Release লিংকে ট্যাপ করুন।
2. **Assets** সেকশন থেকে `youtuber-sathi-v1.0.0-beta.1.apk` ফাইলটি ডাউনলোড করুন।
3. ডাউনলোড শেষ হলে ফাইলটিতে ট্যাপ করুন।
4. **"Install unknown apps"** পারমিশন চাইলে **Settings** → আপনার ব্রাউজার → **Allow from this source** অন করুন।
5. **Install** চেপে সম্পন্ন করুন এবং **YouTuber Sathi** অ্যাপটি খুলুন।

## টিম মেম্বারদের সাথে শেয়ার

- বন্ধু/টিম মেম্বারদের সরাসরি উপরের **GitHub Release** লিংকটি পাঠান।
- অ্যাপটি একই রিলিজ Signing Key দিয়ে স্বাক্ষরিত (ভবিষ্যতের সব Update APK একই কী দিয়ে তৈরি হবে, তাই পুরনো অ্যাপ ডিলিট না করেই আপডেট ইনস্টল হবে)।

## কোন কোন External সেটআপ এখনো বাকি (Full Live `v1.0.0`-এর জন্য)

- **Backend Cloud Run URL** ডেপ্লয় করা ও `API_BASE_URL` সেট করা।
- **Google Places API Server Key** (`Maps Platform Demo API Server Key`) IP আনলক সিদ্ধান্ত (Starter Tier-এ থাকা ফ্রি কী ব্যবহার নাকি বিলিংসহ static IP)।
- **YouTube Data API v3 & Analytics OAuth 2.0** (আপনার ফোনে লগইন না থাকা **অন্য Google Account** দিয়ে সঠিক চ্যানেল নির্বাচন ও অনুমোদনের জন্য `prompt=select_account consent` তৈরি আছে)।
- **Gemini API Key** (`GEMINI_API_KEY` — আপনার ব্যক্তিগত Gemini সাবস্ক্রিপশন API অ্যাক্সেস দেয় না)।
- **Firebase SHA-1 Fingerprint:** `BE:1B:33:E4:44:34:BC:FE:3A:4C:6D:26:83:9A:B2:2E:58:F0:54:C6`
