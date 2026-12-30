# GOBLE by Mido MB

![Android](https://img.shields.io/badge/Platform-Android-green)
![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue)
![Cloudflare Workers](https://img.shields.io/badge/Backend-Cloudflare%20Workers-orange)

**GOBLE by Mido MB** — الموقع الرسمي: [mido-mb.github.io](https://mido-mb.github.io/) — **GOBLE** هو مساعد ذكاء اصطناعي عربي هادئ وشامل لتطبيق أندرويد، مصمم ليكون رفيقك اليومي في المحادثة والدراسة والبحث والعمل.

---

## نبذة

يجمع GOBLE بين المحادثة الحية وأدوات عملية في واجهة عربية واحدة، مع خادم وسيط يحمي مفتاح الذكاء الاصطناعي ويبقيه بعيداً عن التطبيق.

## الميزات

- 💬 **محادثة حية** مع المساعد
- ✏️ **مخرجات قابلة للتحرير**
- 📚 **مساعدة في الدراسة**
- 🔎 **بحث عميق**
- 📊 **تحليل الجداول**
- 🎙️ **محادثة صوتية**

## الشاشات

| الشاشة | الوصف |
|---|---|
| Home | الشاشة الرئيسية |
| Chat | المحادثة مع المساعد |
| Tools | الأدوات |
| Artifacts | الأعمال والمخرجات |
| Personalization | التخصيص |
| Settings | الإعدادات |

## التقنيات

- **التطبيق:** Kotlin + Jetpack Compose (Android)
- **الخادم:** Cloudflare Worker بلغة TypeScript
- **الذكاء الاصطناعي:** Gemini عبر الخادم الوسيط، والمفتاح محفوظ في الخادم فقط

## بنية المشروع

```
GOBLE/
├── app/                    # تطبيق الأندرويد
├── worker/                 # خادم Cloudflare Worker
├── gradle/                 # إعدادات Gradle
├── .github/workflows/      # البناء التلقائي
└── metadata.json           # وصف المشروع
```

## الخادم

يعمل الخادم كوسيط بين التطبيق و Gemini:

- `GET /health` — فحص حالة الخادم
- `POST /v1/generate` — توليد الردود

يُضبط عنوان الخادم في التطبيق عبر `GOBLE_PROXY_URL` في ملف `local.properties`.

## بناء التطبيق

1. افتح المشروع في Android Studio
2. أضف `GOBLE_PROXY_URL` في `local.properties`
3. ابنِ التطبيق وشغّله على هاتفك

## ملاحظات

- المشروع قيد التطوير النشط
- لا تضع مفتاح Gemini داخل التطبيق أبداً؛ مكانه الخادم فقط
