# خادم GOBLE على Cloudflare Worker

هذا المجلد يحتوي على خادم وسيط آمن يربط تطبيق **GOBLE** بنموذج Gemini عبر بث حي (SSE)، مع:
- التحقق من **رمز التفعيل** (رفض أي طلب بلا رمز صالح برمز `401`).
- **حد يومي** للطلبات لكل رمز (يدعم KV للتخزين الدائم).
- مسار فحص الحالة **`/health`** دون كشف أي سر.
- رسالة **`الخادم لم يُجهّز بعد`** تلقائياً عند غياب مفتاح API.

## خطوات النشر (مجاناً عبر Cloudflare Workers)

1. ثبّت Wrangler وسجّل الدخول:
   ```bash
   npm install -g wrangler
   wrangler login
   ```
2. ادخل إلى مجلد الخادم وانشره:
   ```bash
   cd worker
   npm install
   wrangler deploy
   ```
3. (اختياري ومُوصى به) أنشئ مساحة KV لحفظ عداد الحد اليومي:
   ```bash
   wrangler kv:namespace create GOBLE_QUOTA
   ```
   ثم أضف المعرّف داخل `wrangler.toml` وأعد النشر.

## كيفية إضافة `GEMINI_API_KEY` ورموز التفعيل بأمان

لا تكتب المفتاح أبداً داخل الكود أو المستودع. أضفه من لوحة Cloudflare:

1. افتح **Cloudflare Dashboard** → **Workers & Pages**.
2. اختر العامل **`goble-worker`**.
3. ادخل إلى **Settings** → **Variables and Secrets**.
4. اضغط **Add** واختر نوع **Secret**:
   - الاسم: `GEMINI_API_KEY`
   - القيمة: *(مفتاحك الخاص)*
5. أضف متغيراً سرياً آخر باسم `ACTIVATION_TOKENS`:
   - القيمة: رموز تفعيل مفصولة بفواصل، مثال: `MY_SECRET_TOKEN_1,MY_SECRET_TOKEN_2`
6. اضغط **Deploy / Save**.

## الربط مع تطبيق GOBLE

1. افتح تطبيق **GOBLE** → **الإعدادات** → **الخادم والتفعيل**.
2. ضع رابط الـ Worker في حقل **رابط الخادم** (مثال: `https://goble-worker.<account>.workers.dev`).
3. ضع أحد رموز التفعيل في حقل **رمز التفعيل** (يُحفظ مشفراً عبر Android Keystore).
4. اضغط **فحص الاتصال** للتأكد من أن الحالة أصبحت **الخادم متصل وجاهز**.
